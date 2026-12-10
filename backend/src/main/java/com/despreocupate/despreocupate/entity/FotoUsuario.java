package com.despreocupate.despreocupate.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// Foto de perfil de un usuario. Está en una tabla aparte para que la imagen
// solo se cargue cuando se pide, y no cada vez que se lee un usuario.
@Entity
@Table(name = "foto_usuario")
public class FotoUsuario {

    @Id
    @Column(name = "id_usuario")
    private Integer idUsuario;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] imagen;

    @Column(nullable = false, length = 50)
    private String tipo;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    public Integer getIdUsuario() { return idUsuario; }
    public void setIdUsuario(Integer idUsuario) { this.idUsuario = idUsuario; }

    public byte[] getImagen() { return imagen; }
    public void setImagen(byte[] imagen) { this.imagen = imagen; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(LocalDateTime fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }
}
