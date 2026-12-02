package com.payloadexpress_ecommerce.api.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProdutoRequest(
        @NotBlank String codigo,
        @NotBlank String nome,
        @NotBlank String descricao,
        @NotNull @Positive BigDecimal preco,
        @PositiveOrZero int quantidadeEmEstoque,
        @Size(max = 80) String categoria,
        @Size(max = 500) String imagemUrl) {
    public ProdutoRequest(String codigo, String nome, String descricao, BigDecimal preco, int quantidadeEmEstoque) {
        this(codigo, nome, descricao, preco, quantidadeEmEstoque, "Outros", null);
    }
}
