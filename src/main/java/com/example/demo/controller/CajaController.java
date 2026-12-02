package com.example.demo.controller;

import com.example.demo.model.Caja;
import com.example.demo.model.Usuario;
import com.example.demo.model.Venta;
import com.example.demo.repository.CajaRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.VentaRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/cajas")
public class CajaController {

        private final CajaRepository cajaRepository;
        private final VentaRepository ventaRepository;
        private final UsuarioRepository usuarioRepository;

        public CajaController(
                        CajaRepository cajaRepository,
                        VentaRepository ventaRepository,
                        UsuarioRepository usuarioRepository) {

                this.cajaRepository = cajaRepository;
                this.ventaRepository = ventaRepository;
                this.usuarioRepository = usuarioRepository;
        }

        private Usuario obtenerUsuario(HttpSession session) {

                Long usuarioId = (Long) session.getAttribute("usuarioId");

                if (usuarioId == null) {
                        return null;
                }

                return usuarioRepository.findById(usuarioId).orElse(null);
        }

        private boolean esAdministrador(Usuario usuario) {
                return usuario != null
                                && "ADMINISTRADOR".equalsIgnoreCase(usuario.getRol());
        }

        private List<Venta> obtenerVentasCaja(Caja caja) {

                if (caja.getId() == null) {
                        return List.of();
                }

                return ventaRepository.findByCajaId(caja.getId());
        }

        private double calcularEfectivoEsperado(Caja caja) {

                double ventasEfectivo = obtenerVentasCaja(caja)
                                .stream()
                                .filter(v -> "EFECTIVO".equalsIgnoreCase(v.getMetodoPago()))
                                .mapToDouble(Venta::getTotal)
                                .sum();

                return caja.getMontoInicial() + ventasEfectivo;
        }

        private void completarNombres(Caja caja) {

                if (caja.getUsuarioAperturaId() != null) {
                        usuarioRepository.findById(caja.getUsuarioAperturaId())
                                        .map(Usuario::getNombre)
                                        .ifPresent(caja::setUsuarioAperturaNombre);
                }

                if (caja.getUsuarioCierreId() != null) {
                        usuarioRepository.findById(caja.getUsuarioCierreId())
                                        .map(Usuario::getNombre)
                                        .ifPresent(caja::setUsuarioCierreNombre);
                }
        }

        @GetMapping("/actual")
        public ResponseEntity<?> cajaActual(HttpSession session) {

                Usuario usuario = obtenerUsuario(session);

                if (usuario == null) {
                        return ResponseEntity.status(401)
                                        .body(Map.of("error", "Debe iniciar sesión"));
                }

                Caja caja = cajaRepository
                                .findFirstByAbiertaTrueAndUsuarioAperturaId(usuario.getId())
                                .orElse(null);

                if (caja == null) {
                        return ResponseEntity.ok(Map.of("abierta", false));
                }

                caja.setEfectivoEsperado(calcularEfectivoEsperado(caja));
                completarNombres(caja);

                return ResponseEntity.ok(caja);
        }

        @GetMapping("/actual/resumen")
        public ResponseEntity<?> resumenCajaActual(HttpSession session) {

                Usuario usuario = obtenerUsuario(session);

                if (usuario == null) {
                        return ResponseEntity.status(401)
                                        .body("Debe iniciar sesión");
                }

                Caja caja = cajaRepository
                                .findFirstByAbiertaTrueAndUsuarioAperturaId(usuario.getId())
                                .orElse(null);

                if (caja == null) {
                        return ResponseEntity.badRequest()
                                        .body("No tienes una caja abierta.");
                }

                List<Venta> ventas = obtenerVentasCaja(caja);

                List<Venta> ventasEfectivo = ventas.stream()
                                .filter(v -> "EFECTIVO".equalsIgnoreCase(v.getMetodoPago()))
                                .toList();

                Map<String, Double> totalesPorMetodoPago = ventas.stream()
                                .collect(Collectors.groupingBy(
                                                v -> v.getMetodoPago() == null
                                                                ? "SIN DEFINIR"
                                                                : v.getMetodoPago(),
                                                LinkedHashMap::new,
                                                Collectors.summingDouble(Venta::getTotal)));

                double totalEfectivo = ventasEfectivo.stream()
                                .mapToDouble(Venta::getTotal)
                                .sum();

                Map<String, Object> resumen = new LinkedHashMap<>();

                resumen.put("idCaja", caja.getId());
                resumen.put("montoInicial", caja.getMontoInicial());
                resumen.put("cantidadVentasEfectivo", ventasEfectivo.size());
                resumen.put("totalVentasEfectivo", totalEfectivo);
                resumen.put("efectivoEsperado", caja.getMontoInicial() + totalEfectivo);
                resumen.put("totalesPorMetodoPago", totalesPorMetodoPago);
                resumen.put("movimientosEfectivo", ventasEfectivo);

                return ResponseEntity.ok(resumen);
        }

        // Cajas abiertas de otros usuarios para informar al siguiente cajero.
        @GetMapping("/abiertas/otras")
        public ResponseEntity<?> cajasAbiertasDeOtrosUsuarios(HttpSession session) {

                Usuario usuario = obtenerUsuario(session);

                if (usuario == null) {
                        return ResponseEntity.status(401)
                                        .body("Debe iniciar sesión");
                }

                List<Caja> cajas = cajaRepository
                                .findByAbiertaTrueOrderByFechaAperturaAsc()
                                .stream()
                                .filter(c -> !c.getUsuarioAperturaId().equals(usuario.getId()))
                                .toList();

                for (Caja caja : cajas) {
                        caja.setEfectivoEsperado(calcularEfectivoEsperado(caja));
                        completarNombres(caja);
                }

                return ResponseEntity.ok(cajas);
        }

        @PostMapping("/abrir")
        public ResponseEntity<?> abrirCaja(
                        @RequestParam double montoInicial,
                        HttpSession session) {

                Usuario usuario = obtenerUsuario(session);

                if (usuario == null) {
                        return ResponseEntity.status(401)
                                        .body("Debe iniciar sesión para abrir la caja.");
                }

                if (!Double.isFinite(montoInicial) || montoInicial < 0) {
                        return ResponseEntity.badRequest()
                                        .body("El monto inicial no puede ser negativo ni inválido.");
                }

                Caja cajaAbierta = cajaRepository
                                .findFirstByAbiertaTrueAndUsuarioAperturaId(usuario.getId())
                                .orElse(null);

                if (cajaAbierta != null) {
                        return ResponseEntity.badRequest()
                                        .body("Ya tienes una caja abierta. Debes cerrarla antes de abrir otra.");
                }

                Caja caja = new Caja();

                caja.setMontoInicial(montoInicial);
                caja.setMontoFinal(0);
                caja.setEfectivoEsperado(montoInicial);
                caja.setDiferencia(0);
                caja.setFechaApertura(LocalDateTime.now());
                caja.setUsuarioAperturaId(usuario.getId());
                caja.setAbierta(true);

                return ResponseEntity.ok(cajaRepository.save(caja));
        }

        @PostMapping("/cerrar")
        public ResponseEntity<?> cerrarCaja(
                        @RequestParam double montoFinal,
                        HttpSession session) {

                Usuario usuario = obtenerUsuario(session);

                if (usuario == null) {
                        return ResponseEntity.status(401)
                                        .body("Debe iniciar sesión para cerrar la caja.");
                }

                if (!Double.isFinite(montoFinal) || montoFinal < 0) {
                        return ResponseEntity.badRequest()
                                        .body("El monto final no puede ser negativo ni inválido.");
                }

                Caja caja = cajaRepository
                                .findFirstByAbiertaTrueAndUsuarioAperturaId(usuario.getId())
                                .orElse(null);

                if (caja == null) {
                        return ResponseEntity.badRequest()
                                        .body("No tienes una caja abierta para cerrar.");
                }

                double efectivoEsperado = calcularEfectivoEsperado(caja);
                double diferencia = montoFinal - efectivoEsperado;

                caja.setFechaCierre(LocalDateTime.now());
                caja.setEfectivoEsperado(efectivoEsperado);
                caja.setMontoFinal(montoFinal);
                caja.setDiferencia(diferencia);
                caja.setUsuarioCierreId(usuario.getId());
                caja.setAbierta(false);

                return ResponseEntity.ok(cajaRepository.save(caja));
        }

        // Cierre excepcional: únicamente puede realizarlo un administrador.
        @PostMapping("/{id}/cerrar-administrativamente")
        public ResponseEntity<?> cerrarAdministrativamente(
                        @PathVariable Long id,
                        @RequestParam double montoFinal,
                        @RequestParam String motivo,
                        HttpSession session) {

                Usuario administrador = obtenerUsuario(session);

                if (administrador == null) {
                        return ResponseEntity.status(401)
                                        .body("Debe iniciar sesión.");
                }

                if (!esAdministrador(administrador)) {
                        return ResponseEntity.status(403)
                                        .body("Solo un administrador puede realizar este cierre.");
                }

                if (!Double.isFinite(montoFinal) || montoFinal < 0) {
                        return ResponseEntity.badRequest()
                                        .body("El monto final no puede ser negativo ni inválido.");
                }

                if (motivo == null || motivo.trim().isEmpty()) {
                        return ResponseEntity.badRequest()
                                        .body("Debe indicar el motivo del cierre administrativo.");
                }

                Caja caja = cajaRepository.findById(id).orElse(null);

                if (caja == null) {
                        return ResponseEntity.notFound().build();
                }

                if (!caja.isAbierta()) {
                        return ResponseEntity.badRequest()
                                        .body("Esta caja ya está cerrada.");
                }

                double efectivoEsperado = calcularEfectivoEsperado(caja);

                caja.setFechaCierre(LocalDateTime.now());
                caja.setEfectivoEsperado(efectivoEsperado);
                caja.setMontoFinal(montoFinal);
                caja.setDiferencia(montoFinal - efectivoEsperado);
                caja.setUsuarioCierreId(administrador.getId());
                caja.setCierreAdministrativo(true);
                caja.setMotivoCierre(motivo.trim());
                caja.setAbierta(false);

                completarNombres(caja);

                return ResponseEntity.ok(cajaRepository.save(caja));
        }

        @GetMapping
        public ResponseEntity<?> listar(HttpSession session) {

                Usuario usuario = obtenerUsuario(session);

                if (usuario == null) {
                        return ResponseEntity.status(401)
                                        .body("Debe iniciar sesión.");
                }

                if (!esAdministrador(usuario)) {
                        return ResponseEntity.status(403)
                                        .body("No tiene permiso para consultar el historial completo de cajas.");
                }

                List<Caja> cajas = cajaRepository.findAll();

                for (Caja caja : cajas) {
                        caja.setEfectivoEsperado(calcularEfectivoEsperado(caja));
                        completarNombres(caja);
                }

                return ResponseEntity.ok(cajas);
        }
}