package com.payloadexpress_ecommerce.modelo;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="movimentacoes_estoque")
public class MovimentacaoEstoque {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="produto_codigo",nullable=false,length=40) private String produtoCodigo;
    @Column(name="pedido_numero",length=40) private String pedidoNumero;
    @Column(nullable=false,length=15) private String tipo;
    @Column(nullable=false) private int quantidade;
    @Column(name="criado_em",nullable=false)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.TIMESTAMP)
    private Instant criadoEm = Instant.now();
    protected MovimentacaoEstoque() {}
    public MovimentacaoEstoque(String produto, String pedido, String tipo, int quantidade) {
        this.produtoCodigo=produto; this.pedidoNumero=pedido; this.tipo=tipo; this.quantidade=quantidade;
    }
}
