package com.payloadexpress_ecommerce.api.dto;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CPF;
public record RegisterRequest(@NotBlank @Size(max=120) String nome,
    @NotBlank @Email @Size(max=160) String email, @NotBlank @Size(max=14) @CPF String cpf,
    @NotBlank @Size(max=30) @Pattern(regexp="[0-9()+.\\s-]+",message="Telefone contém caracteres inválidos.") @Pattern(regexp="(?:\\D*\\d){10,11}\\D*") String telefone,
    @NotBlank @Size(min=8,max=72) String senha) {
    public RegisterRequest {
        email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
        nome = nome == null ? null : nome.trim();
        telefone = telefone == null ? null : telefone.trim();
        cpf = cpf == null ? null : cpf.trim();
    }
}
