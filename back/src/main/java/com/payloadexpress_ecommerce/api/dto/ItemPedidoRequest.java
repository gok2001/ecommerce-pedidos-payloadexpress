package com.payloadexpress_ecommerce.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record ItemPedidoRequest(@NotBlank String codigoProduto, @Positive int quantidade) {}
