package com.payloadexpress_ecommerce.api.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ProdutoRequest(
        @NotBlank String codigo,
        @NotBlank String nome,
        @NotBlank String descricao,
        @NotNull @Positive BigDecimal preco,
        @PositiveOrZero int quantidadeEmEstoque) {}
