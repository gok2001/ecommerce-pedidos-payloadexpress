package com.payloadexpress_ecommerce.api.dto;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public record PedidoRequest(
        @NotBlank String numero,
        @NotBlank String documentoCliente,
        @NotBlank String data,
        @NotEmpty List<@Valid ItemPedidoRequest> itens) {}
