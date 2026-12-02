package com.example.demo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;

import java.time.LocalDateTime;

@Entity
public class Caja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private double montoInicial;
    private double montoFinal;
    private double efectivoEsperado;
    private double diferencia;

    private LocalDateTime fechaApertura;
    private LocalDateTime fechaCierre;

    private boolean abierta;

    private Long usuarioAperturaId;
    private Long usuarioCierreId;

    // Registro de salida sin cerrar la caja
    private LocalDateTime fechaSalidaSinCierre;
    private String motivoSalidaSinCierre;

    // Registro de cierre excepcional realizado por administrador
    private boolean cierreAdministrativo;
    private String motivoCierre;

    @Transient
    private String usuarioAperturaNombre;

    @Transient
    private String usuarioCierreNombre;

    public Caja() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public double getMontoInicial() {
        return montoInicial;
    }

    public void setMontoInicial(double montoInicial) {
        this.montoInicial = montoInicial;
    }

    public double getMontoFinal() {
        return montoFinal;
    }

    public void setMontoFinal(double montoFinal) {
        this.montoFinal = montoFinal;
    }

    public double getEfectivoEsperado() {
        return efectivoEsperado;
    }

    public void setEfectivoEsperado(double efectivoEsperado) {
        this.efectivoEsperado = efectivoEsperado;
    }

    public double getDiferencia() {
        return diferencia;
    }

    public void setDiferencia(double diferencia) {
        this.diferencia = diferencia;
    }

    public LocalDateTime getFechaApertura() {
        return fechaApertura;
    }

    public void setFechaApertura(LocalDateTime fechaApertura) {
        this.fechaApertura = fechaApertura;
    }

    public LocalDateTime getFechaCierre() {
        return fechaCierre;
    }

    public void setFechaCierre(LocalDateTime fechaCierre) {
        this.fechaCierre = fechaCierre;
    }

    public boolean isAbierta() {
        return abierta;
    }

    public void setAbierta(boolean abierta) {
        this.abierta = abierta;
    }

    public Long getUsuarioAperturaId() {
        return usuarioAperturaId;
    }

    public void setUsuarioAperturaId(Long usuarioAperturaId) {
        this.usuarioAperturaId = usuarioAperturaId;
    }

    public Long getUsuarioCierreId() {
        return usuarioCierreId;
    }

    public void setUsuarioCierreId(Long usuarioCierreId) {
        this.usuarioCierreId = usuarioCierreId;
    }

    public LocalDateTime getFechaSalidaSinCierre() {
        return fechaSalidaSinCierre;
    }

    public void setFechaSalidaSinCierre(LocalDateTime fechaSalidaSinCierre) {
        this.fechaSalidaSinCierre = fechaSalidaSinCierre;
    }

    public String getMotivoSalidaSinCierre() {
        return motivoSalidaSinCierre;
    }

    public void setMotivoSalidaSinCierre(String motivoSalidaSinCierre) {
        this.motivoSalidaSinCierre = motivoSalidaSinCierre;
    }

    public boolean isCierreAdministrativo() {
        return cierreAdministrativo;
    }

    public void setCierreAdministrativo(boolean cierreAdministrativo) {
        this.cierreAdministrativo = cierreAdministrativo;
    }

    public String getMotivoCierre() {
        return motivoCierre;
    }

    public void setMotivoCierre(String motivoCierre) {
        this.motivoCierre = motivoCierre;
    }

    public String getUsuarioAperturaNombre() {
        return usuarioAperturaNombre;
    }

    public void setUsuarioAperturaNombre(String usuarioAperturaNombre) {
        this.usuarioAperturaNombre = usuarioAperturaNombre;
    }

    public String getUsuarioCierreNombre() {
        return usuarioCierreNombre;
    }

    public void setUsuarioCierreNombre(String usuarioCierreNombre) {
        this.usuarioCierreNombre = usuarioCierreNombre;
    }
}