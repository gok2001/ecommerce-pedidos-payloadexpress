package com.payloadexpress_ecommerce.api.dto;

import jakarta.validation.constraints.NotBlank;

public record AtualizarSituacaoPedidoRequest(@NotBlank String situacao) {}
