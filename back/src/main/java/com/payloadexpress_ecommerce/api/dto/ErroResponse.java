package com.payloadexpress_ecommerce.api.dto;

import java.time.Instant;

public record ErroResponse(Instant timestamp, int status, @com.fasterxml.jackson.annotation.JsonProperty("error") String erro, @com.fasterxml.jackson.annotation.JsonProperty("message") String mensagem, @com.fasterxml.jackson.annotation.JsonProperty("path") String caminho) {}
