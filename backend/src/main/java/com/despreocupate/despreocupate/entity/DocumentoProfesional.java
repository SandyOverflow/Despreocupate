package com.despreocupate.despreocupate.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

// Documento acreditativo (título o colegiación) que sube el profesional al registrarse.
// El administrador lo revisa antes de verificarlo.
@Entity
@Table(name = "documento_profesional")
public class DocumentoProfesional {

    @Id
    @Column(name = "id_profesional")
    private Integer idProfesional;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] archivo;

    @Column(name = "nombre_archivo", nullable = false, length = 255)
    private String nombreArchivo;

    @Column(nullable = false, length = 100)
    private String tipo;

    @Column(name = "fecha_subida")
    private LocalDate fechaSubida;

    public Integer getIdProfesional() { return idProfesional; }
    public void setIdProfesional(Integer idProfesional) { this.idProfesional = idProfesional; }

    public byte[] getArchivo() { return archivo; }
    public void setArchivo(byte[] archivo) { this.archivo = archivo; }

    public String getNombreArchivo() { return nombreArchivo; }
    public void setNombreArchivo(String nombreArchivo) { this.nombreArchivo = nombreArchivo; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public LocalDate getFechaSubida() { return fechaSubida; }
    public void setFechaSubida(LocalDate fechaSubida) { this.fechaSubida = fechaSubida; }
}
