package com.payloadexpress_ecommerce.api.dto;
import java.time.Instant;
import com.fasterxml.jackson.annotation.JsonProperty;
public record ClienteResponse(String nome, @JsonProperty("cpf") String documento, String email, String telefone,
    String endereco, boolean ativo, Instant criadoEm) {
    @JsonProperty public String id() { return documento; }
}
