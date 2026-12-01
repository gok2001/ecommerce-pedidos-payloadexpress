package com.payloadexpress_ecommerce.modelo;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "itens_pedido")
public class ItemPedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_codigo", nullable = false)
    private Produto produto;
    @Column(nullable = false)
    private int quantidade;
    @Column(name = "preco_praticado", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoPraticado;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_numero", nullable = false)
    private Pedido pedido;

    @Column(name = "nome_produto", length = 120)
    private String nomeProduto;
    @Column(name = "snapshot_reconstruido", nullable = false)
    private boolean snapshotReconstruido;
    public String getNomeProduto() { return nomeProduto; }
    public boolean isSnapshotReconstruido() { return snapshotReconstruido; }

    protected ItemPedido() {
    }

    public ItemPedido(Produto produto, int quantidade, BigDecimal precoPraticado){
        if (produto == null) {
            throw new IllegalArgumentException("Produto é obrigatório.");
        }

        if (quantidade <= 0) {
            throw new IllegalArgumentException("Quantidade deve ser positiva.");
        }

        if (precoPraticado == null || precoPraticado.signum() <= 0) {
            throw new IllegalArgumentException("Preço praticado deve ser positivo.");
        }

        this.produto = produto;
        this.nomeProduto = produto.getNome();
        this.quantidade = quantidade;
        this.precoPraticado = precoPraticado;
    }

    public Produto getProduto() {
        return produto;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public BigDecimal getPrecoPraticado() {
        return precoPraticado;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public BigDecimal calcularSubtotal(){
        return precoPraticado.multiply(BigDecimal.valueOf(quantidade));
    }

    @Override
    public String toString(){
        return String.format("[%s] %s x %d = R$ %s", produto.getCodigo(), produto.getNome(), quantidade, calcularSubtotal());
    }
}
