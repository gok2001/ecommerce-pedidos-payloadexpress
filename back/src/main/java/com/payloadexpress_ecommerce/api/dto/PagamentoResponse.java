package com.payloadexpress_ecommerce.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PagamentoResponse(Long id, String pedidoNumero, String tipo, String situacao,
        BigDecimal valor, String comprovante, LocalDateTime dataHora) {}
