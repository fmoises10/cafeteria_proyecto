package com.example.demo.controller;

import com.example.demo.model.Contenedor;
import com.example.demo.model.Consumo;
import com.example.demo.model.Insumo;
import com.example.demo.repository.ContenedorRepository;
import com.example.demo.repository.ConsumoRepository;
import com.example.demo.repository.InsumoRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/contenedores")
public class ContenedorController {

        private final ContenedorRepository contenedorRepository;
        private final InsumoRepository insumoRepository;
        private final ConsumoRepository consumoRepository;

        public ContenedorController(
                        ContenedorRepository contenedorRepository,
                        InsumoRepository insumoRepository,
                        ConsumoRepository consumoRepository) {

                this.contenedorRepository = contenedorRepository;
                this.insumoRepository = insumoRepository;
                this.consumoRepository = consumoRepository;
        }

        // Registrar contenedor y trasladar su carga inicial desde el almacén.
        @PostMapping
        @Transactional
        public ResponseEntity<?> guardar(@RequestBody Contenedor contenedor) {

                if (contenedor.getInsumoId() == null
                                || contenedor.getCodigoBarras() == null
                                || contenedor.getCodigoBarras().isBlank()
                                || contenedor.getCapacidadMaxima() <= 0
                                || contenedor.getDosis() <= 0
                                || contenedor.getSaldo() < 0
                                || contenedor.getSaldo() > contenedor.getCapacidadMaxima()) {

                        return ResponseEntity.badRequest()
                                        .body("Verifique los datos del contenedor.");
                }

                boolean codigoExiste = contenedorRepository.findAll()
                                .stream()
                                .anyMatch(c -> c.getCodigoBarras() != null
                                                && c.getCodigoBarras().equals(contenedor.getCodigoBarras()));

                if (codigoExiste) {
                        return ResponseEntity.badRequest()
                                        .body("El código de barras ya está registrado.");
                }

                Insumo insumo = insumoRepository.findById(contenedor.getInsumoId())
                                .orElse(null);

                if (insumo == null) {
                        return ResponseEntity.badRequest()
                                        .body("El insumo seleccionado no existe.");
                }

                if (insumo.getStock() < contenedor.getSaldo()) {
                        return ResponseEntity.badRequest()
                                        .body("Stock insuficiente en almacén. Disponible: "
                                                        + insumo.getStock());
                }

                insumo.setStock(insumo.getStock() - contenedor.getSaldo());
                insumoRepository.save(insumo);

                return ResponseEntity.ok(contenedorRepository.save(contenedor));
        }

        @GetMapping
        public List<Contenedor> listar() {
                return contenedorRepository.findAll();
        }

        @GetMapping("/{id}")
        public Contenedor buscar(@PathVariable Long id) {
                return contenedorRepository.findById(id).orElse(null);
        }

        // Actualizar datos del contenedor sin modificar su saldo.
        @PutMapping("/{id}")
        public ResponseEntity<?> actualizar(
                        @PathVariable Long id,
                        @RequestBody Contenedor datos) {

                Contenedor contenedor = contenedorRepository.findById(id).orElse(null);

                if (contenedor == null) {
                        return ResponseEntity.notFound().build();
                }

                if (datos.getCapacidadMaxima() < contenedor.getSaldo()
                                || datos.getCapacidadMaxima() <= 0
                                || datos.getDosis() <= 0) {

                        return ResponseEntity.badRequest()
                                        .body("La capacidad o la dosis no son válidas.");
                }

                contenedor.setCapacidadMaxima(datos.getCapacidadMaxima());
                contenedor.setDosis(datos.getDosis());

                return ResponseEntity.ok(contenedorRepository.save(contenedor));
        }

        // Recargar un contenedor trasladando stock desde el almacén.
        @PostMapping("/{id}/recargar")
        @Transactional
        public ResponseEntity<?> recargar(
                        @PathVariable Long id,
                        @RequestBody Map<String, Double> datos) {

                Contenedor contenedor = contenedorRepository.findById(id).orElse(null);

                if (contenedor == null) {
                        return ResponseEntity.notFound().build();
                }

                Double cantidad = datos.get("cantidad");

                if (cantidad == null || !Double.isFinite(cantidad) || cantidad <= 0) {
                        return ResponseEntity.badRequest()
                                        .body("La cantidad de recarga debe ser mayor que cero.");
                }

                if (contenedor.getSaldo() + cantidad > contenedor.getCapacidadMaxima()) {
                        return ResponseEntity.badRequest()
                                        .body("La recarga supera la capacidad disponible del contenedor.");
                }

                Insumo insumo = insumoRepository.findById(contenedor.getInsumoId())
                                .orElse(null);

                if (insumo == null) {
                        return ResponseEntity.badRequest()
                                        .body("El insumo asociado no existe.");
                }

                if (insumo.getStock() < cantidad) {
                        return ResponseEntity.badRequest()
                                        .body("Stock insuficiente en almacén. Disponible: "
                                                        + insumo.getStock());
                }

                insumo.setStock(insumo.getStock() - cantidad);
                contenedor.setSaldo(contenedor.getSaldo() + cantidad);

                insumoRepository.save(insumo);
                contenedorRepository.save(contenedor);

                return ResponseEntity.ok(Map.of(
                                "mensaje", "Contenedor recargado correctamente.",
                                "saldoContenedor", contenedor.getSaldo(),
                                "stockAlmacen", insumo.getStock()));
        }

        // Consumo manual mediante código de barras.
        @PostMapping("/consumir")
        @Transactional
        public ResponseEntity<String> consumir(
                        @RequestParam String codigoBarras,
                        HttpSession session) {

                Long usuarioId = (Long) session.getAttribute("usuarioId");

                if (usuarioId == null) {
                        return ResponseEntity.status(401)
                                        .body("Debe iniciar sesión para registrar un consumo.");
                }

                Contenedor contenedor = contenedorRepository.findAll()
                                .stream()
                                .filter(c -> c.getCodigoBarras() != null
                                                && c.getCodigoBarras().equals(codigoBarras))
                                .findFirst()
                                .orElse(null);

                if (contenedor == null) {
                        return ResponseEntity.badRequest()
                                        .body("Código de barras no encontrado.");
                }

                if (contenedor.getSaldo() < contenedor.getDosis()) {
                        return ResponseEntity.badRequest()
                                        .body("Saldo insuficiente en el contenedor.");
                }

                Insumo insumo = insumoRepository.findById(contenedor.getInsumoId())
                                .orElse(null);

                if (insumo == null) {
                        return ResponseEntity.badRequest()
                                        .body("El insumo asociado no existe.");
                }

                contenedor.setSaldo(contenedor.getSaldo() - contenedor.getDosis());
                contenedorRepository.save(contenedor);

                Consumo consumo = new Consumo();
                consumo.setContenedorId(contenedor.getId());
                consumo.setInsumoId(insumo.getId());
                consumo.setUsuarioId(usuarioId);
                consumo.setCantidad(contenedor.getDosis());
                consumo.setFecha(LocalDateTime.now());

                consumoRepository.save(consumo);

                return ResponseEntity.ok("Consumo realizado correctamente.");
        }
}