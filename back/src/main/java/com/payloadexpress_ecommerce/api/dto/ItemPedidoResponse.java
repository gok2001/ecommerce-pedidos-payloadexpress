package com.payloadexpress_ecommerce.api.dto;

import java.math.BigDecimal;

public record ItemPedidoResponse(String codigoProduto, String nomeProduto, int quantidade,
        BigDecimal precoPraticado, BigDecimal subtotal) {}
