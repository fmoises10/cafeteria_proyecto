
package com.example.demo.controller;

import com.example.demo.model.Usuario;
import com.example.demo.repository.UsuarioRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;

    private static final Pattern PATRON_NOMBRE = Pattern.compile("^[\\p{L}]+(?:[ '\\-][\\p{L}]+)*$");

    // Acepta números, letras y separadores habituales del CI.
    private static final Pattern PATRON_CI = Pattern.compile("^[\\p{L}0-9]+(?:[ .\\-/][\\p{L}0-9]+)*$");

    private static final Pattern PATRON_USERNAME = Pattern.compile("^[a-zA-Z0-9._-]{3,30}$");

    private static final Pattern PATRON_EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public UsuarioController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @PostMapping
    public ResponseEntity<?> guardar(@RequestBody Usuario datos) {

        String nombre = limpiar(datos.getNombre());
        String apellidos = limpiar(datos.getApellidos());
        String ci = normalizar(datos.getCi());
        String username = normalizarUsername(datos.getUsername());
        String password = datos.getPassword();
        String rol = limpiar(datos.getRol());
        String email = limpiar(datos.getEmail());

        ResponseEntity<?> validacion = validarDatos(
                nombre, apellidos, ci, username, password, rol, email);

        if (validacion != null) {
            return validacion;
        }

        if (usuarioRepository.findByCiIgnoreCase(ci).isPresent()) {
            return error("Ya existe un trabajador registrado con ese CI.");
        }

        if (usuarioRepository.findByUsernameIgnoreCase(username).isPresent()) {
            return error("Ese nombre de usuario ya está registrado.");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setApellidos(apellidos);
        usuario.setCi(ci);
        usuario.setUsername(username);
        usuario.setEmail(email);
        usuario.setPassword(password);
        usuario.setRol(rol);
        usuario.setActivo(true);

        return ResponseEntity.ok(
                respuestaUsuario(usuarioRepository.save(usuario)));
    }

    @GetMapping
    public List<Map<String, Object>> listar() {

        List<Map<String, Object>> resultado = new ArrayList<>();

        for (Usuario usuario : usuarioRepository.findAll()) {
            resultado.add(respuestaUsuario(usuario));
        }

        return resultado;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> buscar(@PathVariable Long id) {

        Usuario usuario = usuarioRepository.findById(id).orElse(null);

        if (usuario == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(respuestaUsuario(usuario));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable Long id,
            @RequestBody Usuario datos) {

        Usuario usuario = usuarioRepository.findById(id).orElse(null);

        if (usuario == null) {
            return ResponseEntity.notFound().build();
        }

        String nombre = limpiar(datos.getNombre());
        String apellidos = limpiar(datos.getApellidos());
        String ci = normalizar(datos.getCi());
        String username = normalizarUsername(datos.getUsername());
        String rol = limpiar(datos.getRol());
        String email = limpiar(datos.getEmail());

        if (nombre == null || apellidos == null || rol == null) {
            return error("Nombre, apellidos y rol son obligatorios.");
        }

        if (!PATRON_NOMBRE.matcher(nombre).matches()) {
            return error("El nombre solo puede contener letras, espacios y guiones.");
        }

        if (!PATRON_NOMBRE.matcher(apellidos).matches()) {
            return error("Los apellidos solo pueden contener letras, espacios y guiones.");
        }

        if (ci != null && !PATRON_CI.matcher(ci).matches()) {
            return error("El CI contiene caracteres no válidos.");
        }

        if (username != null && !PATRON_USERNAME.matcher(username).matches()) {
            return error(
                    "El usuario debe tener entre 3 y 30 caracteres y solo puede contener letras, números, puntos, guiones o guiones bajos.");
        }

        if (email != null && !PATRON_EMAIL.matcher(email).matches()) {
            return error("El correo electrónico no tiene un formato válido.");
        }

        if (!rol.equals("ADMINISTRADOR") && !rol.equals("CAJERO")) {
            return error("El rol seleccionado no es válido.");
        }

        if (ci != null) {
            Optional<Usuario> existente = usuarioRepository.findByCiIgnoreCase(ci);

            if (existente.isPresent() && !existente.get().getId().equals(id)) {
                return error("Ese CI ya pertenece a otro trabajador.");
            }
        }

        if (username != null) {
            Optional<Usuario> existente = usuarioRepository.findByUsernameIgnoreCase(username);

            if (existente.isPresent() && !existente.get().getId().equals(id)) {
                return error("Ese nombre de usuario ya pertenece a otra cuenta.");
            }
        }

        usuario.setNombre(nombre);
        usuario.setApellidos(apellidos);
        usuario.setCi(ci);
        usuario.setUsername(username);
        usuario.setEmail(email);
        usuario.setRol(rol);

        if (datos.getPassword() != null
                && !datos.getPassword().trim().isEmpty()) {

            if (datos.getPassword().length() < 8) {
                return error("La contraseña debe tener al menos 8 caracteres.");
            }

            usuario.setPassword(datos.getPassword());
        }

        return ResponseEntity.ok(
                respuestaUsuario(usuarioRepository.save(usuario)));
    }

    @PutMapping("/{id}/desactivar")
    public ResponseEntity<?> desactivar(@PathVariable Long id) {

        Usuario usuario = usuarioRepository.findById(id).orElse(null);

        if (usuario == null) {
            return ResponseEntity.notFound().build();
        }

        usuario.setActivo(false);

        return ResponseEntity.ok(
                respuestaUsuario(usuarioRepository.save(usuario)));
    }

    @PutMapping("/{id}/activar")
    public ResponseEntity<?> activar(@PathVariable Long id) {

        Usuario usuario = usuarioRepository.findById(id).orElse(null);

        if (usuario == null) {
            return ResponseEntity.notFound().build();
        }

        usuario.setActivo(true);

        return ResponseEntity.ok(
                respuestaUsuario(usuarioRepository.save(usuario)));
    }

    private ResponseEntity<?> validarDatos(
            String nombre,
            String apellidos,
            String ci,
            String username,
            String password,
            String rol,
            String email) {

        if (nombre == null || apellidos == null || ci == null
                || username == null || password == null
                || password.trim().isEmpty() || rol == null) {

            return error("Nombre, apellidos, CI, usuario, contraseña y rol son obligatorios.");
        }

        if (!PATRON_NOMBRE.matcher(nombre).matches()) {
            return error("El nombre solo puede contener letras, espacios y guiones.");
        }

        if (!PATRON_NOMBRE.matcher(apellidos).matches()) {
            return error("Los apellidos solo pueden contener letras, espacios y guiones.");
        }

        if (!PATRON_CI.matcher(ci).matches()) {
            return error("El CI contiene caracteres no válidos.");
        }

        if (!PATRON_USERNAME.matcher(username).matches()) {
            return error(
                    "El usuario debe tener entre 3 y 30 caracteres y solo puede contener letras, números, puntos, guiones o guiones bajos.");
        }

        if (password.length() < 8) {
            return error("La contraseña debe tener al menos 8 caracteres.");
        }

        if (email != null && !PATRON_EMAIL.matcher(email).matches()) {
            return error("El correo electrónico no tiene un formato válido.");
        }

        if (!rol.equals("ADMINISTRADOR") && !rol.equals("CAJERO")) {
            return error("El rol seleccionado no es válido.");
        }

        return null;
    }

    private Map<String, Object> respuestaUsuario(Usuario usuario) {

        Map<String, Object> resultado = new LinkedHashMap<>();

        resultado.put("id", usuario.getId());
        resultado.put("nombre", usuario.getNombre());
        resultado.put("apellidos", usuario.getApellidos());
        resultado.put("nombreCompleto", nombreCompleto(usuario));
        resultado.put("ci", usuario.getCi());
        resultado.put("username", usuario.getUsername());
        resultado.put("email", usuario.getEmail());
        resultado.put("rol", usuario.getRol());
        resultado.put("activo", usuario.isActivo());

        return resultado;
    }

    private String nombreCompleto(Usuario usuario) {
        String nombre = usuario.getNombre() == null ? "" : usuario.getNombre();
        String apellidos = usuario.getApellidos() == null ? "" : usuario.getApellidos();

        return (nombre + " " + apellidos).trim();
    }

    private ResponseEntity<Map<String, String>> error(String mensaje) {
        return ResponseEntity.badRequest()
                .body(Collections.singletonMap("mensaje", mensaje));
    }

    private String limpiar(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }

        return valor.trim();
    }

    private String normalizar(String valor) {
        String limpio = limpiar(valor);
        return limpio == null ? null : limpio.toUpperCase();
    }

    private String normalizarUsername(String valor) {
        String limpio = limpiar(valor);
        return limpio == null ? null : limpio.toLowerCase();
    }
}
