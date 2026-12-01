package com.payloadexpress_ecommerce.modelo;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="historico_pedido")
public class HistoricoPedido {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="pedido_numero",nullable=false,length=40) private String pedidoNumero;
    @Column(nullable=false,length=20) private String status;
    @Column(name="criado_em",nullable=false)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.TIMESTAMP)
    private Instant criadoEm = Instant.now();
    protected HistoricoPedido() {}
    public HistoricoPedido(Pedido pedido) { this.pedidoNumero=pedido.getNumero(); this.status=pedido.getSituacaoPedido().name(); }
}
