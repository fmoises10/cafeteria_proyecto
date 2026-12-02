package com.example.demo.controller;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.LoginResponse;
import com.example.demo.model.Caja;
import com.example.demo.model.Usuario;
import com.example.demo.repository.CajaRepository;
import com.example.demo.repository.UsuarioRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/login")
public class LoginController {

        private final UsuarioRepository usuarioRepository;
        private final CajaRepository cajaRepository;

        public LoginController(
                        UsuarioRepository usuarioRepository,
                        CajaRepository cajaRepository) {

                this.usuarioRepository = usuarioRepository;
                this.cajaRepository = cajaRepository;
        }

        @PostMapping
        public ResponseEntity<?> login(
                        @RequestBody LoginRequest datos,
                        HttpSession session) {

                String identificador = datos.getUsuario();

                if (identificador == null || identificador.trim().isEmpty()) {
                        identificador = datos.getEmail();
                }

                if (identificador == null || datos.getPassword() == null) {
                        return ResponseEntity.status(401)
                                        .body("Credenciales incorrectas");
                }

                identificador = identificador.trim();

                Usuario usuario = usuarioRepository
                                .findByUsernameIgnoreCase(identificador)
                                .orElse(null);

                if (usuario == null) {
                        usuario = usuarioRepository
                                        .findByEmailIgnoreCase(identificador)
                                        .orElse(null);
                }

                if (usuario == null
                                || !datos.getPassword().equals(usuario.getPassword())
                                || !usuario.isActivo()) {

                        return ResponseEntity.status(401)
                                        .body("Credenciales incorrectas");
                }

                session.setAttribute("usuarioId", usuario.getId());

                return ResponseEntity.ok(crearRespuesta(usuario));
        }

        @GetMapping("/actual")
        public ResponseEntity<?> usuarioActual(HttpSession session) {

                Long usuarioId = (Long) session.getAttribute("usuarioId");

                if (usuarioId == null) {
                        return ResponseEntity.status(401)
                                        .body("No hay una sesión activa");
                }

                Usuario usuario = usuarioRepository
                                .findById(usuarioId)
                                .orElse(null);

                if (usuario == null || !usuario.isActivo()) {
                        session.invalidate();

                        return ResponseEntity.status(401)
                                        .body("Sesión no válida");
                }

                return ResponseEntity.ok(crearRespuesta(usuario));
        }

        @PostMapping("/logout")
        public ResponseEntity<?> logout(
                        @RequestParam(required = false) String motivo,
                        HttpSession session) {

                Long usuarioId = (Long) session.getAttribute("usuarioId");

                if (usuarioId == null) {
                        session.invalidate();

                        return ResponseEntity.ok("Sesión cerrada");
                }

                Caja caja = cajaRepository
                                .findFirstByAbiertaTrueAndUsuarioAperturaId(usuarioId)
                                .orElse(null);

                if (caja != null) {

                        if (motivo == null || motivo.trim().isEmpty()) {

                                Map<String, Object> respuesta = new LinkedHashMap<>();

                                respuesta.put("requiereConfirmacion", true);
                                respuesta.put("cajaId", caja.getId());
                                respuesta.put(
                                                "mensaje",
                                                "Tienes una caja abierta. Puedes cerrarla antes de salir o indicar el motivo para dejarla abierta.");

                                return ResponseEntity.status(HttpStatus.CONFLICT)
                                                .body(respuesta);
                        }

                        caja.setFechaSalidaSinCierre(LocalDateTime.now());
                        caja.setMotivoSalidaSinCierre(motivo.trim());

                        cajaRepository.save(caja);
                }

                session.invalidate();

                return ResponseEntity.ok("Sesión cerrada correctamente");
        }

        private LoginResponse crearRespuesta(Usuario usuario) {

                return new LoginResponse(
                                usuario.getId(),
                                usuario.getNombre(),
                                usuario.getCi(),
                                usuario.getUsername(),
                                usuario.getEmail(),
                                usuario.getRol());
        }
}