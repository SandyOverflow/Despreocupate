package com.despreocupate.despreocupate.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "sesion")
public class Sesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 250, unique = true)
    private String token;

    @Column
    private LocalDate inicio;

    @Column
    private LocalDate expiracion;

    @PrePersist
    protected void onCreate() {
        if (this.inicio == null) {
            this.inicio = LocalDate.now();
        }
        if (this.expiracion == null) {
            this.expiracion = this.inicio.plusDays(7);
        }
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public LocalDate getInicio() { return inicio; }
    public void setInicio(LocalDate inicio) { this.inicio = inicio; }

    public LocalDate getExpiracion() { return expiracion; }
    public void setExpiracion(LocalDate expiracion) { this.expiracion = expiracion; }
}