package com.payloadexpress_ecommerce.modelo;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.payloadexpress_ecommerce.excecao.EstoqueInsuficienteException;

@Entity
@Table(name = "produtos")
public class Produto {

    @Id
    @Column(length = 40, nullable = false)
    private String codigo;
    @Column(nullable = false, length = 120)
    private String nome;
    @Column(nullable = false, length = 1000)
    private String descricao;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;
    @Column(name = "quantidade_estoque", nullable = false)
    private int quantidadeEmEstoque;
    @Column(nullable = false)
    private boolean ativo;
    @Column(length = 80)
    private String categoria;
    @Column(name = "imagem_url", length = 500)
    private String imagemUrl;

    protected Produto() {
        this.codigo = null;
    }
    public Produto(String codigo, String nome, String descricao, BigDecimal preco, int quantidadeEmEstoque) {
        this(codigo, nome, descricao, preco, quantidadeEmEstoque, "Outros", null);
    }

    public Produto(String codigo, String nome, String descricao, BigDecimal preco, int quantidadeEmEstoque,
            String categoria, String imagemUrl) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Código do produto é obrigatório.");
        }
        
        this.codigo = codigo;
        setNome(nome);
        setDescricao(descricao);
        setPreco(preco);
        setQuantidadeEmEstoque(quantidadeEmEstoque);
        setCategoria(categoria);
        setImagemUrl(imagemUrl);

        this.ativo = true;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    /**
     * Define o nome do produto.
     *
     * @param nome nome do produto, não pode ser nulo ou vazio
     * @throws IllegalArgumentException se o nome for nulo ou vazio
     */
    public void setNome(String nome) {

        validarTexto(nome, "Nome");

        this.nome = nome.trim();
    }

    public String getDescricao() {
        return descricao;
    }

    /**
     * Define a descrição do produto.
     *
     * @param descricao descrição do produto, não pode ser nula ou vazia
     * @throws IllegalArgumentException se a descrição for nula ou vazia
     */
    public void setDescricao(String descricao) {

        validarTexto(descricao, "Descrição");

        this.descricao = descricao.trim();
    }

    public BigDecimal getPreco() {
        return preco;
    }

    /**
     * Define o preço do produto.
     *
     * @param preco preço do produto, não pode ser nulo ou negativo
     * @throws IllegalArgumentException se o preço for nulo ou negativo
     */
    public void setPreco(BigDecimal preco) {
        if (preco == null || preco.signum() <= 0 ) {
            throw new IllegalArgumentException("Preço deve ser maior que zero.");
        }

        this.preco = preco;
    }

    public int getQuantidadeEmEstoque() {
        return quantidadeEmEstoque;
    }

    /**
     * Define a quantidade disponível em estoque.
     *
     * @param quantidadeEmEstoque quantidade em estoque, não pode ser negativa
     * @throws IllegalArgumentException se a quantidade for negativa
     */
    public void setQuantidadeEmEstoque(int quantidadeEmEstoque) {
        if (quantidadeEmEstoque < 0) {
            throw new IllegalArgumentException("Estoque não pode ser negativo.");
        }

        this.quantidadeEmEstoque = quantidadeEmEstoque;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public String getCategoria() { return categoria; }

    public void setCategoria(String categoria) {
        this.categoria = categoria == null || categoria.isBlank() ? "Outros" : categoria.trim();
    }

    public String getImagemUrl() { return imagemUrl; }

    public void setImagemUrl(String imagemUrl) {
        this.imagemUrl = imagemUrl == null || imagemUrl.isBlank() ? null : imagemUrl.trim();
    }

    public void ativar() {
        this.ativo = true;
    }

    public void desativar() {
        this.ativo = false;
    }

    public boolean temEstoqueDisponivel(int quantidadeDesejada) {
        if (quantidadeDesejada <= 0) {
            throw new IllegalArgumentException("Quantidade deve ser positiva.");
        }

        return ativo && quantidadeEmEstoque >= quantidadeDesejada;
    }

    public void baixarEstoque(int quantidade) throws EstoqueInsuficienteException {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("Quantidade deve ser positiva.");
        }

        if (!ativo) {
            throw new IllegalStateException("Produto inativo " + nome);
        }
      
        if (quantidade > quantidadeEmEstoque) {
            throw new EstoqueInsuficienteException(this, quantidade);
        }
      
        this.quantidadeEmEstoque -= quantidade;
    }

    public void reporEstoque(int quantidade) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("Reposição deve ser positiva.");
        }

        quantidadeEmEstoque = Math.addExact(quantidadeEmEstoque, quantidade);
    }

    /** 
     * Valida textos utilizados nos atributos do produto.
     *
     * @param valor texto a ser validado
     * @param nomeCampo nome do campo utilizado na mensagem de erro
     * @throws IllegalArgumentException se o texto for nulo ou vazio
     */
    private void validarTexto(String valor, String nomeCampo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(nomeCampo + " não pode ser nulo ou vazio.");
        }
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - R$ %.2f (%d em estoque) - %s", codigo, nome, preco, quantidadeEmEstoque, descricao);
    }

    @Override 
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }

        if (!(o instanceof Produto produto)) {
            return false;
        }

        return this.codigo.equals(produto.codigo);
    }

    @Override 
    public int hashCode() {
        return codigo.hashCode();
    }
}
