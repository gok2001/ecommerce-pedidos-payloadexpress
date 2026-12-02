package com.payloadexpress_ecommerce.api.dto;

import java.math.BigDecimal;

public record ProdutoResponse(String codigo, String nome, String descricao, BigDecimal preco,
        int quantidadeEmEstoque, boolean ativo, String categoria, String imagemUrl) {}
