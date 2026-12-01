package com.payloadexpress_ecommerce.modelo;
import jakarta.persistence.*;
@Entity @Table(name="categorias")
public class Categoria {
    @Id @Column(length=80) private String nome;
    protected Categoria() {}
    public Categoria(String nome) { this.nome = nome; }
    public String getNome() { return nome; }
}
