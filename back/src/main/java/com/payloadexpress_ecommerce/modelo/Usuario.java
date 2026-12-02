package com.payloadexpress_ecommerce.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuarios")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PerfilUsuario perfil;

    @Column(nullable = false)
    private boolean ativo = true;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_documento", unique = true)
    private Cliente cliente;

    protected Usuario() {}

    public Usuario(String nome, String email, String senhaHash, PerfilUsuario perfil, Cliente cliente) {
        if (nome == null || nome.isBlank()) throw new IllegalArgumentException("Nome do usuário é obrigatório.");
        if (email == null || email.isBlank()) throw new IllegalArgumentException("E-mail do usuário é obrigatório.");
        if (senhaHash == null || senhaHash.isBlank()) throw new IllegalArgumentException("Senha do usuário é obrigatória.");
        this.nome = nome.trim();
        this.email = email.trim().toLowerCase();
        this.senhaHash = senhaHash;
        this.perfil = perfil;
        this.cliente = cliente;
        this.ativo = true;
    }

    public Long getId() { return id; }
    public String getNome() { return cliente != null ? cliente.getNome() : nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public PerfilUsuario getPerfil() { return perfil; }
    public boolean isAtivo() { return ativo; }
    public Cliente getCliente() { return cliente; }

    public void desativar() { this.ativo = false; }

    public void atualizarEmail(String email) {
        if (email == null || email.isBlank()) throw new IllegalArgumentException("E-mail é obrigatório.");
        this.email = email.trim().toLowerCase();
    }
}
