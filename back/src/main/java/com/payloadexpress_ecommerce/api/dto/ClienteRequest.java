package com.payloadexpress_ecommerce.api.dto;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CPF;
public record ClienteRequest(
    @NotBlank @Size(max=120) String nome,
    @JsonAlias("cpf") @NotBlank @Size(max=14) @CPF String documento,
    @NotBlank @Email @Size(max=160) String email,
    @NotBlank @Size(max=30) @Pattern(regexp="[0-9()+.\\s-]+",message="Telefone contém caracteres inválidos.") @Pattern(regexp="(?:\\D*\\d){10,11}\\D*", message="Telefone deve conter DDD e 10 ou 11 dígitos.") String telefone,
    @Size(max=240) String endereco) {
    public ClienteRequest {
        email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
        nome = nome == null ? null : nome.trim();
        telefone = telefone == null ? null : telefone.trim();
        documento = documento == null ? null : documento.trim();
    }
}
