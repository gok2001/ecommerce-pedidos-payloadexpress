package com.payloadexpress_ecommerce.api.dto;

import java.math.BigDecimal;

public record ItemPedidoResponse(@com.fasterxml.jackson.annotation.JsonProperty("produtoId") String codigoProduto, @com.fasterxml.jackson.annotation.JsonProperty("nome") String nomeProduto, int quantidade,
        @com.fasterxml.jackson.annotation.JsonProperty("precoUnitario") BigDecimal precoPraticado, BigDecimal subtotal, boolean snapshotReconstruido) {}
