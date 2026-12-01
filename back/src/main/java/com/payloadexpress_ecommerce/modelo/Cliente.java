package com.payloadexpress_ecommerce.modelo;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

// Classe responsável pelo cadastro de clientes
// Herda dados da class Pessoa
@Entity
@Table(name = "clientes")
public class Cliente extends Pessoa {

    @Column(nullable = false, unique = true, length = 160)
    private String email;
    @Column(nullable = false, length = 20)
    private String telefone;
    @Column(nullable = false, length = 240)
    private String endereco;
    @Column(nullable = false)
    private boolean ativo = true;
    @OneToMany(mappedBy = "cliente")
    private List<Pedido> pedidos = new ArrayList<>();

    protected Cliente() {
        super();
    }

    public Cliente(String nome, String cpf, String email, String telefone, String endereco) {

        super(nome, cpf);

        setEmail(email);
        setTelefone(telefone);
        setEndereco(endereco);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || !email.trim().matches("[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")) {
            throw new IllegalArgumentException("Email inválido. Informe um endereço no formato nome@dominio.com");
        }

        this.email = email.trim();
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        if (telefone == null || !telefone.replaceAll("\\D", "").matches("\\d{10,11}")) {
            throw new IllegalArgumentException("Telefone deve conter DDD e 10 ou 11 dígitos.");
        }

        this.telefone = telefone.replaceAll("\\D", "");
    }

    public String getEndereco() {
        return endereco;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void desativar() {
        this.ativo = false;
    }

    public void ativar() {
        this.ativo = true;
    }

    public List<Pedido> getPedidos() {
        return pedidos;
    }

    public void setEndereco(String endereco) {
        if (endereco == null || endereco.isBlank()) {
            throw new IllegalArgumentException("Endereço é obrigatório.");
        }
        
        this.endereco = endereco.trim();
    }

    @Override
    public String getIdentificacao() {
        return getNome() + " (CPF " + getDocumento() + ")";
    }

    public String retornaIdentificacaoCliente() {
        return "Nome: " + getNome()
                + "\nCPF: " + getDocumento()
                + "\nEmail: " + email
                + "\nTelefone: " + telefone
                + "\nEndereço: " + endereco;
    }
}
