package com.despreocupate.despreocupate.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "paciente")
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_paciente")
    private Integer idPaciente;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(length = 30)
    private String genero;

    @Column(name = "objetivos_bienestar", columnDefinition = "TEXT")
    private String objetivosBienestar;

    @Column(name = "tarjeta_sanitaria", length = 30)
    private String tarjetaSanitaria;

    @Column(name = "codigo_postal", length = 5)
    private String codigoPostal;

    @Column(length = 100)
    private String ciudad;

    public Integer getIdPaciente() { return idPaciente; }
    public void setIdPaciente(Integer idPaciente) { this.idPaciente = idPaciente; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }

    public String getObjetivosBienestar() { return objetivosBienestar; }
    public void setObjetivosBienestar(String objetivosBienestar) { this.objetivosBienestar = objetivosBienestar; }

    public String getTarjetaSanitaria() { return tarjetaSanitaria; }
    public void setTarjetaSanitaria(String tarjetaSanitaria) { this.tarjetaSanitaria = tarjetaSanitaria; }

    public String getCodigoPostal() { return codigoPostal; }
    public void setCodigoPostal(String codigoPostal) { this.codigoPostal = codigoPostal; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
}