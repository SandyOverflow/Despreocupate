package com.despreocupate.despreocupate.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "profesional")
public class Profesional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_profesional")
    private Integer idProfesional;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(length = 100)
    private String especialidad;

    @Column(name = "numero_colegiado", length = 100)
    private String numeroColegiado;

    @Column(length = 100)
    private String titulacion;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(nullable = false)
    private Boolean verificado = false;

    @Column(name = "anyos_experiencia")
    private Integer anyosExperiencia = 0;

    @Column(length = 100)
    private String ciudad;

    @Column(name = "precio_hora", nullable = false, precision = 6, scale = 2)
    private BigDecimal precioHora = new BigDecimal("50.00");

    @Column(name = "documento_acreditativo", length = 255)
    private String documentoAcreditativo;

    @PrePersist
    protected void onCreate() {
        if (this.verificado == null) {
            this.verificado = false;
        }
        if (this.anyosExperiencia == null) {
            this.anyosExperiencia = 0;
        }
        if (this.precioHora == null) {
            this.precioHora = new BigDecimal("50.00");
        }
    }

    public Integer getIdProfesional() { return idProfesional; }
    public void setIdProfesional(Integer idProfesional) { this.idProfesional = idProfesional; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }

    public String getNumeroColegiado() { return numeroColegiado; }
    public void setNumeroColegiado(String numeroColegiado) { this.numeroColegiado = numeroColegiado; }

    public String getTitulacion() { return titulacion; }
    public void setTitulacion(String titulacion) { this.titulacion = titulacion; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Boolean getVerificado() { return verificado; }
    public void setVerificado(Boolean verificado) { this.verificado = verificado; }

    public Integer getAnyosExperiencia() { return anyosExperiencia; }
    public void setAnyosExperiencia(Integer anyosExperiencia) { this.anyosExperiencia = anyosExperiencia; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }

    public BigDecimal getPrecioHora() { return precioHora; }
    public void setPrecioHora(BigDecimal precioHora) { this.precioHora = precioHora; }

    public String getDocumentoAcreditativo() { return documentoAcreditativo; }
    public void setDocumentoAcreditativo(String documentoAcreditativo) { this.documentoAcreditativo = documentoAcreditativo; }
}