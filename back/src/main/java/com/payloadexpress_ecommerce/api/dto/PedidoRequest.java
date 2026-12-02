package com.payloadexpress_ecommerce.api.dto;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record PedidoRequest(
        @NotBlank String numero,
        @NotBlank String documentoCliente,
        @NotBlank String data,
        @NotEmpty List<@Valid ItemPedidoRequest> itens,
        @Size(max = 500) String enderecoEntrega) {
    public PedidoRequest(String numero, String documentoCliente, String data, List<ItemPedidoRequest> itens) {
        this(numero, documentoCliente, data, itens, null);
    }
}
