package com.payloadexpress_ecommerce.api.dto;

public record ClienteResponse(String nome, String documento, String email, String telefone,
        String endereco, boolean ativo) {}
