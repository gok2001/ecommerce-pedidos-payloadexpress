package com.payloadexpress_ecommerce.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
        @NotBlank @Size(min = 3, max = 120) String nome,
        @NotBlank @Pattern(regexp = "(?:\\d{11}|\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2})", message = "CPF deve ter 11 dígitos.") String documento,
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "(?:\\D*\\d){10,11}\\D*", message = "Telefone deve conter DDD e 10 ou 11 dígitos.") String telefone,
        @NotBlank @Size(max = 240) String endereco,
        @NotBlank @Size(min = 8, max = 72, message = "A senha deve conter entre 8 e 72 caracteres.") String senha) {}
