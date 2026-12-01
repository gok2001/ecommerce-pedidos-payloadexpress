package com.payloadexpress_ecommerce.api.dto;
import jakarta.validation.constraints.*;
public record AuthRequest(@NotBlank @Email @Size(max=160) String email, @NotBlank @Size(max=72) String senha) {
    public AuthRequest {
        email = email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
