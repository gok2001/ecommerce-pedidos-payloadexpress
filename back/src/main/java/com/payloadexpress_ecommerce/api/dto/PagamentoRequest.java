package com.payloadexpress_ecommerce.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PagamentoRequest(@NotBlank String tipo, @NotNull Boolean aprovado) {}
