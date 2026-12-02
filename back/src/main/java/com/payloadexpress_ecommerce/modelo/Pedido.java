package com.payloadexpress_ecommerce.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import com.payloadexpress_ecommerce.excecao.EstoqueInsuficienteException;
import com.payloadexpress_ecommerce.excecao.PagamentoRecusadoException;
import com.payloadexpress_ecommerce.excecao.PedidoInvalidoException;

// Classe responsável pela criação de pedidos
@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @Column(length = 40, nullable = false)
    private String numero;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_documento", nullable = false)
    private Cliente cliente;
    @Column(name = "data_pedido", nullable = false, length = 10)
    private String data;
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemPedido> listaDeItens = new ArrayList<>();
    @Enumerated(EnumType.STRING)
    @Column(name = "situacao_pedido", nullable = false, length = 20)
    private SituacaoPedido situacaoPedido = SituacaoPedido.PENDENTE;
    @Transient
    private ProcessadorPagamento formaPagamento;
    @Enumerated(EnumType.STRING)
    @Column(name = "situacao_pagamento", nullable = false, length = 20)
    private SituacaoPagamento situacaoPagamento = SituacaoPagamento.ABERTO;
    @Column(length = 80)
    private String tipoPagamento;
    @Column(length = 240)
    private String comprovante;
    @Column(name = "endereco_entrega", nullable = false, length = 500)
    private String enderecoEntrega;

    protected Pedido() {
        this.numero = null;
        this.cliente = null;
        this.data = null;
    }
    public Pedido(String numero, Cliente cliente, String data, SituacaoPedido situacaoPedido) {
        if (numero == null || numero.isBlank()) {
            throw new IllegalArgumentException("Número do pedido é obrigatório.");
        }

        if (cliente == null) {
            throw new IllegalArgumentException("Cliente é obrigatório.");
        }

        if (data == null || data.isBlank()) {
            throw new IllegalArgumentException("Data do pedido é obrigatória.");
        }

        if (situacaoPedido != SituacaoPedido.PENDENTE) {
            throw new IllegalArgumentException("Novo pedido deve começar PENDENTE.");
        }

        try {
            this.data = LocalDate.parse(data.trim()).toString();
        } catch (DateTimeParseException erro) {
            throw new IllegalArgumentException(
                "Data do pedido inválida. Use o formato AAAA-MM-DD, por exemplo 2026-11-25",
                erro
            );
        }

        this.numero = numero.trim();
        this.cliente = cliente;
        this.enderecoEntrega = cliente.getEndereco();
    }

    public String getNumero() {
        return numero;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public String getData() {
        return data;
    }

    public SituacaoPedido getSituacaoPedido() {
        return situacaoPedido;
    }

    public SituacaoPagamento getSituacaoPagamento() {
        return situacaoPagamento;
    }

    public ProcessadorPagamento getFormaPagamento() {
        return formaPagamento;
    }

    public String getComprovante() {
        return comprovante;
    }

    public String getEnderecoEntrega() { return enderecoEntrega; }

    public void definirEnderecoEntrega(String endereco) {
        if (endereco == null || endereco.isBlank()) throw new IllegalArgumentException("Endereço de entrega é obrigatório.");
        if (endereco.length() > 500) throw new IllegalArgumentException("Endereço de entrega deve ter até 500 caracteres.");
        this.enderecoEntrega = endereco.trim();
    }

    public List<ItemPedido> getListaDeItens() {
        return Collections.unmodifiableList(listaDeItens);
    }

    public void adicionarItem(Produto produto) throws EstoqueInsuficienteException {
        adicionarItem(produto, 1);
    }

    public void adicionarItem(Produto produto, int quantidade) throws EstoqueInsuficienteException {
        validarEdicao();

        if (produto == null) {
            throw new IllegalArgumentException("Produto é obrigatório.");
        }

        if (quantidade <= 0) {
            throw new IllegalArgumentException("Quantidade deve ser positiva.");
        }

        if (!produto.isAtivo()) {
            throw new IllegalStateException("Produto inativo: " + produto.getNome());
        }

        ItemPedido itemPedido = new ItemPedido(produto, quantidade, produto.getPreco());
        produto.baixarEstoque(quantidade);
        itemPedido.setPedido(this);
        listaDeItens.add(itemPedido);
    }

    public BigDecimal calcularValorTotal() {
        BigDecimal total = BigDecimal.ZERO;

        for (ItemPedido item : listaDeItens) {
            total = total.add(item.calcularSubtotal());
        }

        return total;
    }
    
    public void registrarPagamentoPendente(String tipo) throws PedidoInvalidoException {
        if (tipo == null || tipo.isBlank()) {
            throw new IllegalArgumentException("Tipo de pagamento é obrigatório.");
        }
        if (situacaoPedido != SituacaoPedido.PENDENTE || situacaoPagamento != SituacaoPagamento.ABERTO) {
            throw new PedidoInvalidoException("somente pedidos pendentes e não pagos podem registrar pagamento pendente.");
        }
        this.tipoPagamento = tipo.trim().toUpperCase();
    }

    public boolean pagar(ProcessadorPagamento processador) throws PedidoInvalidoException, PagamentoRecusadoException {
        if (processador == null) {
            throw new IllegalArgumentException("Forma de pagamento é obrigatória.");
        }

        if (situacaoPagamento == SituacaoPagamento.PAGO || situacaoPedido != SituacaoPedido.PENDENTE) {
            throw new PedidoInvalidoException("somente pedidos pendentes e não pagos podem ser pagos.");
        }

        if (listaDeItens.isEmpty()) {
            throw new PedidoInvalidoException("pedido não possui itens");
        }

        BigDecimal total = calcularValorTotal();

        if (!processador.processar(total)) {
            throw new PagamentoRecusadoException(processador, "transação não aprovada (verifique limite ou compensação).");
        }

        this.formaPagamento = processador;
        this.tipoPagamento = processador.getDescricao();
        this.comprovante = processador.getComprovante();
        this.situacaoPagamento = SituacaoPagamento.PAGO;
        this.situacaoPedido = SituacaoPedido.PROCESSANDO;

        return true;
    }

    public void marcarComoEnviado() throws PedidoInvalidoException{
        if (situacaoPedido != SituacaoPedido.PROCESSANDO || situacaoPagamento != SituacaoPagamento.PAGO) {
            throw new PedidoInvalidoException("pedido deve estar pago e PROCESSANDO para envio.");
        }

        situacaoPedido = SituacaoPedido.ENVIADO;
    }

    public void marcarComoEntregue() throws PedidoInvalidoException {
        if (situacaoPedido != SituacaoPedido.ENVIADO) {
            throw new PedidoInvalidoException("pedido deve estar ENVIADO para entrega.");
        }

        situacaoPedido = SituacaoPedido.ENTREGUE;
    }

    public void cancelar() throws PedidoInvalidoException{
        if (situacaoPedido != SituacaoPedido.PENDENTE || situacaoPagamento != SituacaoPagamento.ABERTO) {
            throw new PedidoInvalidoException("somente pedidos pendentes e não pagos podem ser cancelados.");
        }

        for (ItemPedido item : listaDeItens) {
            item.getProduto().reporEstoque(item.getQuantidade());
        }

        situacaoPedido = SituacaoPedido.CANCELADO;
    }

    private void validarEdicao() {
        if (situacaoPedido != SituacaoPedido.PENDENTE || situacaoPagamento != SituacaoPagamento.ABERTO) {
            throw new IllegalStateException("Somente pedidos pendentes e não pagos aceitam itens.");
        }
    }

    public String getTipoPagamento() {
        return tipoPagamento;
    }

    public void limparItensParaEdicao() {
        validarEdicao();
        for (ItemPedido item : listaDeItens) {
            item.getProduto().reporEstoque(item.getQuantidade());
        }
        listaDeItens.clear();
    }

    public void atualizarCabecalho(Cliente cliente, String data) {
        validarEdicao();
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente é obrigatório.");
        }
        if (data == null || data.isBlank()) {
            throw new IllegalArgumentException("Data do pedido é obrigatória.");
        }
        try {
            this.data = LocalDate.parse(data.trim()).toString();
        } catch (DateTimeParseException erro) {
            throw new IllegalArgumentException("Data do pedido inválida. Use o formato AAAA-MM-DD.", erro);
        }
        this.cliente = cliente;
    }

    @Override
    public String toString() {
        return String.format(
            "Pedido %s | Cliente: %s | Data: %s | Situação: %s | Pagamento: %s | Total: R$ %s",
            numero,
            cliente.getNome(),
            data,
            situacaoPedido,
            situacaoPagamento,
            calcularValorTotal()
        );
    }
}
