package com.payloadexpress_ecommerce.api.dto;

import java.math.BigDecimal;
import java.util.List;
import com.payloadexpress_ecommerce.modelo.SituacaoPagamento;
import com.payloadexpress_ecommerce.modelo.SituacaoPedido;

public record PedidoResponse(String numero, String documentoCliente, String data,
        SituacaoPedido situacao, SituacaoPagamento pagamento, String comprovante,
        BigDecimal valorTotal, List<ItemPedidoResponse> itens, String tipoPagamento, String enderecoEntrega) {}
