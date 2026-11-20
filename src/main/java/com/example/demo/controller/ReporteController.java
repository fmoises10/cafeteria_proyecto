
package com.example.demo.controller;

import com.example.demo.model.*;
import com.example.demo.repository.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/reportes")
public class ReporteController {

        private final VentaRepository ventaRepository;
        private final CajaRepository cajaRepository;
        private final ConsumoRepository consumoRepository;
        private final ContenedorRepository contenedorRepository;
        private final InsumoRepository insumoRepository;
        private final UsuarioRepository usuarioRepository;
        private final DetalleVentaRepository detalleVentaRepository;
        private final ProductoRepository productoRepository;

        public ReporteController(
                        VentaRepository ventaRepository,
                        CajaRepository cajaRepository,
                        ConsumoRepository consumoRepository,
                        ContenedorRepository contenedorRepository,
                        InsumoRepository insumoRepository,
                        UsuarioRepository usuarioRepository,
                        DetalleVentaRepository detalleVentaRepository,
                        ProductoRepository productoRepository) {

                this.ventaRepository = ventaRepository;
                this.cajaRepository = cajaRepository;
                this.consumoRepository = consumoRepository;
                this.contenedorRepository = contenedorRepository;
                this.insumoRepository = insumoRepository;
                this.usuarioRepository = usuarioRepository;
                this.detalleVentaRepository = detalleVentaRepository;
                this.productoRepository = productoRepository;
        }

        private String nombreCompleto(Usuario usuario) {
                if (usuario == null) {
                        return "Usuario no identificado";
                }

                String nombre = usuario.getNombre() == null ? "" : usuario.getNombre().trim();
                String apellidos = usuario.getApellidos() == null ? "" : usuario.getApellidos().trim();

                String completo = (nombre + " " + apellidos).trim();

                return completo.isEmpty() ? "Usuario no identificado" : completo;
        }

        private String identificarUsuario(Usuario usuario) {
                if (usuario == null) {
                        return "Usuario no identificado";
                }

                String nombre = nombreCompleto(usuario);
                String ci = usuario.getCi();

                if (ci == null || ci.trim().isEmpty()) {
                        return nombre + " (CI no registrado)";
                }

                return nombre + " (CI: " + ci.trim() + ")";
        }

        @GetMapping("/ventas")
        public Map<String, Object> reporteVentas() {

                List<Venta> ventas = ventaRepository.findAll();

                Map<Long, Usuario> usuarios = new HashMap<>();
                for (Usuario usuario : usuarioRepository.findAll()) {
                        usuarios.put(usuario.getId(), usuario);
                }

                Map<Long, Producto> productos = new HashMap<>();
                for (Producto producto : productoRepository.findAll()) {
                        productos.put(producto.getId(), producto);
                }

                double totalVentas = ventas.stream()
                                .mapToDouble(Venta::getTotal)
                                .sum();

                double efectivo = ventas.stream()
                                .filter(v -> "EFECTIVO".equals(v.getMetodoPago()))
                                .mapToDouble(Venta::getTotal)
                                .sum();

                double qr = ventas.stream()
                                .filter(v -> "QR".equals(v.getMetodoPago()))
                                .mapToDouble(Venta::getTotal)
                                .sum();

                double tarjeta = ventas.stream()
                                .filter(v -> "TARJETA".equals(v.getMetodoPago()))
                                .mapToDouble(Venta::getTotal)
                                .sum();

                List<Map<String, Object>> detalleVentas = new ArrayList<>();

                for (Venta venta : ventas) {

                        Usuario usuario = usuarios.get(venta.getUsuarioId());

                        String nombre = nombreCompleto(usuario);
                        String identificacion = identificarUsuario(usuario);

                        Map<String, Object> registro = new LinkedHashMap<>();

                        registro.put("id", venta.getId());
                        registro.put("fecha", venta.getFecha());
                        registro.put("total", venta.getTotal());
                        registro.put("metodoPago", venta.getMetodoPago());

                        registro.put("usuarioId", venta.getUsuarioId());
                        registro.put("usuario", identificacion);
                        registro.put("vendedor", identificacion);
                        registro.put("nombreUsuario", nombre);
                        registro.put("apellidos", usuario != null ? usuario.getApellidos() : null);
                        registro.put("ci", usuario != null ? usuario.getCi() : null);
                        registro.put("username", usuario != null ? usuario.getUsername() : null);
                        registro.put("rol", usuario != null ? usuario.getRol() : "-");

                        List<Map<String, Object>> productosVenta = new ArrayList<>();

                        List<DetalleVenta> detalles = detalleVentaRepository.findByVentaId(venta.getId());

                        for (DetalleVenta detalle : detalles) {

                                Producto producto = productos.get(detalle.getProductoId());

                                Map<String, Object> item = new LinkedHashMap<>();
                                item.put("nombre",
                                                producto != null ? producto.getNombre() : "Producto no encontrado");
                                item.put("cantidad", detalle.getCantidad());

                                productosVenta.add(item);
                        }

                        registro.put("productos", productosVenta);
                        detalleVentas.add(registro);
                }

                Map<String, Object> reporte = new LinkedHashMap<>();

                reporte.put("cantidadVentas", ventas.size());
                reporte.put("totalVentas", totalVentas);
                reporte.put("efectivo", efectivo);
                reporte.put("qr", qr);
                reporte.put("tarjeta", tarjeta);
                reporte.put("ventas", detalleVentas);

                return reporte;
        }

        @GetMapping("/cajas")
        public List<Caja> reporteCajas() {
                return cajaRepository.findAll();
        }

        @GetMapping("/consumos")
        public Map<String, Object> reporteConsumos() {

                List<Consumo> consumos = consumoRepository.findAll();

                Map<Long, Contenedor> contenedores = new HashMap<>();
                for (Contenedor contenedor : contenedorRepository.findAll()) {
                        contenedores.put(contenedor.getId(), contenedor);
                }

                Map<Long, Insumo> insumos = new HashMap<>();
                for (Insumo insumo : insumoRepository.findAll()) {
                        insumos.put(insumo.getId(), insumo);
                }

                Map<Long, Usuario> usuarios = new HashMap<>();
                for (Usuario usuario : usuarioRepository.findAll()) {
                        usuarios.put(usuario.getId(), usuario);
                }

                Map<Long, Map<String, Object>> totalesPorInsumo = new LinkedHashMap<>();
                List<Map<String, Object>> detalle = new ArrayList<>();

                for (Consumo consumo : consumos) {

                        Contenedor contenedor = contenedores.get(consumo.getContenedorId());
                        Insumo insumo = insumos.get(consumo.getInsumoId());
                        Usuario usuario = usuarios.get(consumo.getUsuarioId());

                        String nombreInsumo = insumo != null ? insumo.getNombre() : "Insumo no encontrado";

                        String unidad = insumo != null ? insumo.getUnidad() : "";

                        String codigoContenedor = contenedor != null ? contenedor.getCodigoBarras() : "-";

                        Map<String, Object> registro = new LinkedHashMap<>();

                        registro.put("id", consumo.getId());
                        registro.put("fecha", consumo.getFecha());
                        registro.put("insumo", nombreInsumo);
                        registro.put("unidad", unidad);
                        registro.put("cantidad", consumo.getCantidad());
                        registro.put("contenedor", codigoContenedor);

                        registro.put("usuario", identificarUsuario(usuario));
                        registro.put("usuarioId", consumo.getUsuarioId());
                        registro.put("ci", usuario != null ? usuario.getCi() : null);

                        detalle.add(registro);

                        Long clave = consumo.getInsumoId();

                        Map<String, Object> resumen = totalesPorInsumo.computeIfAbsent(clave, k -> {
                                Map<String, Object> nuevo = new LinkedHashMap<>();
                                nuevo.put("insumo", nombreInsumo);
                                nuevo.put("unidad", unidad);
                                nuevo.put("cantidadTotal", 0.0);
                                return nuevo;
                        });

                        double cantidadActual = (double) resumen.get("cantidadTotal");

                        resumen.put(
                                        "cantidadTotal",
                                        cantidadActual + consumo.getCantidad());
                }

                Map<String, Object> reporte = new LinkedHashMap<>();

                reporte.put("cantidadRegistros", consumos.size());
                reporte.put("totalPorInsumo", new ArrayList<>(totalesPorInsumo.values()));
                reporte.put("consumos", detalle);

                return reporte;
        }
}
