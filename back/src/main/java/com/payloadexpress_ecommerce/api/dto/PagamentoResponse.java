package com.payloadexpress_ecommerce.api.dto;
import java.math.BigDecimal;
import java.time.Instant;
import com.payloadexpress_ecommerce.modelo.Pagamento;
public record PagamentoResponse(String id,String pedidoId,String metodo,BigDecimal valor,String status,Instant data,String referencia) {
    public static PagamentoResponse de(Pagamento p) { return new PagamentoResponse(p.getId(),p.getPedido().getNumero(),p.getMetodo(),p.getValor(),p.getStatus(),p.getCriadoEm(),p.getReferencia()); }
}
