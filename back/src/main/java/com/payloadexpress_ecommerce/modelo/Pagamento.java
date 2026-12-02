package com.payloadexpress_ecommerce.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "pagamentos")
public class Pagamento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_numero", nullable = false)
    private Pedido pedido;

    @Column(name = "tipo_pagamento", nullable = false, length = 30)
    private String tipo;

    @Column(nullable = false, length = 20)
    private String situacao;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(length = 240)
    private String comprovante;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    protected Pagamento() {}

    public Pagamento(Pedido pedido, String tipo, String situacao, BigDecimal valor, String comprovante) {
        this.pedido = pedido;
        this.tipo = tipo.toUpperCase();
        this.situacao = situacao;
        this.valor = valor;
        this.comprovante = comprovante;
        this.dataHora = LocalDateTime.now();
    }

    @PrePersist
    void preencherData() { if (dataHora == null) dataHora = LocalDateTime.now(); }

    public Long getId() { return id; }
    public Pedido getPedido() { return pedido; }
    public String getTipo() { return tipo; }
    public String getSituacao() { return situacao; }
    public BigDecimal getValor() { return valor; }
    public String getComprovante() { return comprovante; }
    public LocalDateTime getDataHora() { return dataHora; }
}
