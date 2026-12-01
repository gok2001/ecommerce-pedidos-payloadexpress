package com.payloadexpress_ecommerce.modelo;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="usuarios")
public class Usuario {
    @Id @Column(length=36) private String id = UUID.randomUUID().toString();
    @Column(nullable=false, unique=true, length=160) private String email;
    @Column(name="senha_hash", nullable=false, length=100) private String senhaHash;
    @Column(nullable=false, length=10) private String perfil;
    @Column(nullable=false, length=120) private String nome;
    @OneToOne(fetch=FetchType.EAGER) @JoinColumn(name="cliente_documento", unique=true) private Cliente cliente;
    @Column(nullable=false) private boolean ativo = true;
    @Column(name="criado_em", nullable=false)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.TIMESTAMP)
    private Instant criadoEm = Instant.now();
    protected Usuario() {}
    public Usuario(String nome, String email, String hash, String perfil, Cliente cliente) {
        this.nome=nome; this.email=email; this.senhaHash=hash; this.perfil=perfil; this.cliente=cliente;
    }
    public String getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public String getPerfil() { return perfil; }
    public Cliente getCliente() { return cliente; }
    public boolean isAtivo() { return ativo && (cliente == null || cliente.isAtivo()); }
    public void atualizar(String nome, String email) { this.nome=nome; this.email=email; }
}
