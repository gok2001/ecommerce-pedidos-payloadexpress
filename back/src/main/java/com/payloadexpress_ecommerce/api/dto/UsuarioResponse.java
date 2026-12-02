package com.payloadexpress_ecommerce.api.dto;

public record UsuarioResponse(Long id, String nome, String documento, String email,
        String telefone, String endereco, String role) {}
