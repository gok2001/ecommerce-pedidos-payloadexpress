package com.payloadexpress_ecommerce.api.dto;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
public record CheckoutRequest(@NotBlank @Size(max=500) String endereco,
    @NotNull Metodo formaPagamento, @NotEmpty @Size(max=100) List<@NotNull @Valid Item> itens) {
    public enum Metodo { PIX, CARTAO, BOLETO }
    public record Item(@NotBlank @Size(max=40) String produtoId, @Min(1) @Max(1000000) int quantidade) {}
}
