
package com.example.demo.dto;

public class LoginResponse {

    private Long id;
    private String nombre;
    private String ci;
    private String username;
    private String email;
    private String rol;

    public LoginResponse(
            Long id,
            String nombre,
            String email,
            String rol) {
        this(id, nombre, null, null, email, rol);
    }

    public LoginResponse(
            Long id,
            String nombre,
            String ci,
            String username,
            String email,
            String rol) {

        this.id = id;
        this.nombre = nombre;
        this.ci = ci;
        this.username = username;
        this.email = email;
        this.rol = rol;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCi() {
        return ci;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getRol() {
        return rol;
    }
}
