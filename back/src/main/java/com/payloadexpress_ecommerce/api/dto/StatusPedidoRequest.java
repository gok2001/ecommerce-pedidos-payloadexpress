package com.payloadexpress_ecommerce.api.dto;
import jakarta.validation.constraints.NotNull;
import com.payloadexpress_ecommerce.modelo.SituacaoPedido;
public record StatusPedidoRequest(@NotNull SituacaoPedido status) {}
