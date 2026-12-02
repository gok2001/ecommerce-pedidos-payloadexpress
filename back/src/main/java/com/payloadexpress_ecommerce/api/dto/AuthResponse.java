package com.payloadexpress_ecommerce.api.dto;

public record AuthResponse(String token, String tipo, UsuarioResponse usuario) {}
