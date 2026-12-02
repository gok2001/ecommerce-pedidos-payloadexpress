package com.payloadexpress_ecommerce.api;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.payloadexpress_ecommerce.api.dto.AuthResponse;
import com.payloadexpress_ecommerce.api.dto.LoginRequest;
import com.payloadexpress_ecommerce.api.dto.RegistroRequest;
import com.payloadexpress_ecommerce.api.dto.UsuarioResponse;
import com.payloadexpress_ecommerce.servico.AuthService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService service;
    public AuthController(AuthService service) { this.service = service; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registrar(@Valid @RequestBody RegistroRequest request) {
        return service.registrar(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return service.autenticar(request);
    }

    @GetMapping("/me")
    public UsuarioResponse perfil(Authentication authentication) {
        return service.perfil(authentication.getName());
    }
}
