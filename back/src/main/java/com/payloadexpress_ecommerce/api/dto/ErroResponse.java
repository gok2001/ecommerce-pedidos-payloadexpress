package com.payloadexpress_ecommerce.api.dto;

import java.time.Instant;

public record ErroResponse(Instant timestamp, int status, String erro, String mensagem, String caminho) {}
