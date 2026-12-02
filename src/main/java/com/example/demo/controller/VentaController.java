package com.example.demo.controller;

import com.example.demo.model.*;
import com.example.demo.repository.*;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/ventas")
public class VentaController {

    private final VentaRepository ventaRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final ProductoRepository productoRepository;
    private final RecetaRepository recetaRepository;
    private final InsumoRepository insumoRepository;
    private final ContenedorRepository contenedorRepository;
    private final ConsumoRepository consumoRepository;
    private final CajaRepository cajaRepository;

    public VentaController(
            VentaRepository ventaRepository,
            DetalleVentaRepository detalleVentaRepository,
            ProductoRepository productoRepository,
            RecetaRepository recetaRepository,
            InsumoRepository insumoRepository,
            ContenedorRepository contenedorRepository,
            ConsumoRepository consumoRepository,
            CajaRepository cajaRepository) {

        this.ventaRepository = ventaRepository;
        this.detalleVentaRepository = detalleVentaRepository;
        this.productoRepository = productoRepository;
        this.recetaRepository = recetaRepository;
        this.insumoRepository = insumoRepository;
        this.contenedorRepository = contenedorRepository;
        this.consumoRepository = consumoRepository;
        this.cajaRepository = cajaRepository;
    }

    public static class VentaRequest {
        public String metodoPago;
        public List<DetalleRequest> detalles;
    }

    public static class DetalleRequest {
        public Long productoId;
        public Integer cantidad;
    }

    @PostMapping("/completa")
    @Transactional
    public ResponseEntity<?> registrarVentaCompleta(
            @RequestBody VentaRequest request,
            HttpSession session) {

        Long usuarioId = (Long) session.getAttribute("usuarioId");

        if (usuarioId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("error", "Debe iniciar sesión"));
        }

        Caja caja = cajaRepository
                .findFirstByAbiertaTrueAndUsuarioAperturaId(usuarioId)
                .orElse(null);

        if (caja == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error",
                            "No tienes una caja abierta. Debes abrir caja antes de registrar una venta."));
        }

        if (request == null || request.detalles == null
                || request.detalles.isEmpty()) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", "La venta no tiene productos"));
        }

        if (request.metodoPago == null || request.metodoPago.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Seleccione un método de pago"));
        }

        String metodoPago = request.metodoPago.trim().toUpperCase();

        if (!List.of("EFECTIVO", "QR", "TARJETA").contains(metodoPago)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Método de pago no válido"));
        }

        Map<Long, Double> cantidadesInsumos = new LinkedHashMap<>();
        List<DetalleVenta> detallesGuardar = new ArrayList<>();
        double total = 0;

        // Validar productos y calcular insumos necesarios.
        for (DetalleRequest item : request.detalles) {

            if (item.productoId == null
                    || item.cantidad == null
                    || item.cantidad <= 0) {

                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Detalle de venta inválido"));
            }

            Producto producto = productoRepository
                    .findById(item.productoId).orElse(null);

            if (producto == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Producto no encontrado"));
            }

            List<Receta> recetas = recetaRepository.findByProductoId(producto.getId());

            if (recetas.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error",
                                "El producto " + producto.getNombre()
                                        + " no tiene una receta configurada"));
            }

            DetalleVenta detalle = new DetalleVenta();
            detalle.setProductoId(producto.getId());
            detalle.setCantidad(item.cantidad);
            detalle.setPrecio(producto.getPrecio());

            double subtotal = producto.getPrecio() * item.cantidad;
            detalle.setSubtotal(subtotal);

            detallesGuardar.add(detalle);
            total += subtotal;

            for (Receta receta : recetas) {

                double cantidadNecesaria = receta.getCantidad() * item.cantidad;

                cantidadesInsumos.merge(
                        receta.getInsumoId(),
                        cantidadNecesaria,
                        Double::sum);
            }
        }

        // Preparar los contenedores disponibles para cada insumo.
        Map<Long, List<Contenedor>> contenedoresPorInsumo = new LinkedHashMap<>();

        for (Map.Entry<Long, Double> entrada : cantidadesInsumos.entrySet()) {

            Insumo insumo = insumoRepository
                    .findById(entrada.getKey()).orElse(null);

            if (insumo == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Un insumo de la receta no existe"));
            }

            List<Contenedor> contenedores = contenedorRepository.findByInsumoIdOrderByIdAsc(insumo.getId());

            double disponible = contenedores.stream()
                    .mapToDouble(Contenedor::getSaldo)
                    .sum();

            double necesario = entrada.getValue();

            if (disponible + 0.000001 < necesario) {
                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "error",
                                "Cantidad insuficiente en los contenedores de "
                                        + insumo.getNombre()
                                        + ". Disponible: " + disponible
                                        + ", necesario: " + necesario));
            }

            contenedoresPorInsumo.put(insumo.getId(), contenedores);
        }

        // Registrar venta asociada a la caja.
        Venta venta = new Venta();
        venta.setUsuarioId(usuarioId);
        venta.setCajaId(caja.getId());
        venta.setFecha(LocalDateTime.now());
        venta.setMetodoPago(metodoPago);
        venta.setTotal(total);

        Venta ventaGuardada = ventaRepository.save(venta);

        // Registrar detalles.
        for (DetalleVenta detalle : detallesGuardar) {
            detalle.setVentaId(ventaGuardada.getId());
        }

        detalleVentaRepository.saveAll(detallesGuardar);

        // Descontar cantidades de los contenedores y registrar cada consumo.
        List<Contenedor> contenedoresActualizar = new ArrayList<>();
        List<Consumo> consumos = new ArrayList<>();
        LocalDateTime fechaConsumo = LocalDateTime.now();

        for (Map.Entry<Long, Double> entrada : cantidadesInsumos.entrySet()) {

            Long insumoId = entrada.getKey();
            double pendiente = entrada.getValue();

            for (Contenedor contenedor : contenedoresPorInsumo.get(insumoId)) {

                if (pendiente <= 0.000001) {
                    break;
                }

                if (contenedor.getSaldo() <= 0) {
                    continue;
                }

                double cantidadDescontar = Math.min(contenedor.getSaldo(), pendiente);

                contenedor.setSaldo(
                        contenedor.getSaldo() - cantidadDescontar);

                pendiente -= cantidadDescontar;

                contenedoresActualizar.add(contenedor);

                Consumo consumo = new Consumo();
                consumo.setContenedorId(contenedor.getId());
                consumo.setInsumoId(insumoId);
                consumo.setUsuarioId(usuarioId);
                consumo.setVentaId(ventaGuardada.getId());
                consumo.setCantidad(cantidadDescontar);
                consumo.setFecha(fechaConsumo);

                consumos.add(consumo);
            }
        }

        contenedorRepository.saveAll(contenedoresActualizar);
        consumoRepository.saveAll(consumos);

        return ResponseEntity.ok(ventaGuardada);
    }

    // Se conserva el registro anterior.
    @PostMapping
    public ResponseEntity<?> guardar(
            @RequestBody Venta venta,
            HttpSession session) {

        Long usuarioId = (Long) session.getAttribute("usuarioId");

        if (usuarioId == null) {
            return ResponseEntity.status(401)
                    .body("Debe iniciar sesión para registrar una venta");
        }

        Caja caja = cajaRepository
                .findFirstByAbiertaTrueAndUsuarioAperturaId(usuarioId)
                .orElse(null);

        if (caja == null) {
            return ResponseEntity.badRequest()
                    .body("No tienes una caja abierta. Debes abrir caja antes de registrar una venta.");
        }

        venta.setUsuarioId(usuarioId);
        venta.setCajaId(caja.getId());
        venta.setFecha(LocalDateTime.now());

        return ResponseEntity.ok(ventaRepository.save(venta));
    }

    @GetMapping
    public List<Venta> listar() {
        return ventaRepository.findAll();
    }

    @GetMapping("/{id}")
    public Venta buscar(@PathVariable Long id) {
        return ventaRepository.findById(id).orElse(null);
    }
}