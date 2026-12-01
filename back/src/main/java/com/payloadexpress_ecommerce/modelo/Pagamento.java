package com.payloadexpress_ecommerce.modelo;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="pagamentos")
public class Pagamento {
    @Id @Column(length=36) private String id = UUID.randomUUID().toString();
    @OneToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="pedido_numero", unique=true) private Pedido pedido;
    @Column(nullable=false, length=10) private String metodo;
    @Column(nullable=false, precision=12, scale=2) private BigDecimal valor;
    @Column(nullable=false, length=15) private String status;
    @Column(nullable=false, length=100) private String referencia = "SIM-" + UUID.randomUUID();
    @Column(name="criado_em", nullable=false)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.TIMESTAMP)
    private Instant criadoEm = Instant.now();
    protected Pagamento() {}
    public Pagamento(Pedido pedido, String metodo) {
        this.pedido=pedido; this.metodo=metodo; this.valor=pedido.calcularValorTotal();
        this.status=metodo.equals("BOLETO") ? "PENDENTE" : "APROVADO";
    }
    public void aprovar() { if (!status.equals("PENDENTE")) throw new IllegalStateException("Pagamento não está pendente."); status="APROVADO"; }
    public void cancelar() { if (!status.equals("PENDENTE")) throw new IllegalStateException("Pagamento não está pendente."); status="CANCELADO"; }
    public String getId() { return id; }
    public Pedido getPedido() { return pedido; }
    public String getMetodo() { return metodo; }
    public BigDecimal getValor() { return valor; }
    public String getStatus() { return status; }
    public String getReferencia() { return referencia; }
    public Instant getCriadoEm() { return criadoEm; }
}
