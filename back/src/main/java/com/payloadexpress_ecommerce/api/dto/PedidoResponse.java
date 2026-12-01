package com.payloadexpress_ecommerce.api.dto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.payloadexpress_ecommerce.modelo.*;
public record PedidoResponse(@JsonProperty("id") String numero, @JsonProperty("clienteId") String documentoCliente,
    @JsonProperty("dataLegada") String data, @JsonProperty("status") SituacaoPedido situacao,
    SituacaoPagamento pagamento, String comprovante, @JsonProperty("total") BigDecimal valorTotal,
    List<ItemPedidoResponse> itens, String clienteNome, String clienteEmail, String endereco,
    String formaPagamento, Instant dataCriacao, boolean legado) {
    @JsonProperty public BigDecimal subtotal() { return valorTotal; }
}
