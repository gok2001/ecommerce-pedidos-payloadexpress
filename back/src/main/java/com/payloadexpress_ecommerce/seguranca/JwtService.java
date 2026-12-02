package com.payloadexpress_ecommerce.seguranca;

import java.util.Date;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.payloadexpress_ecommerce.modelo.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;

@Service
public class JwtService {
    private final SecretKey chave;
    private final long validadeMs;

    public JwtService(@Value("${app.jwt.secret}") String segredo,
            @Value("${app.jwt.expiration-ms:86400000}") long validadeMs) {
        this.chave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(segredo));
        this.validadeMs = validadeMs;
    }

    public String gerarToken(Usuario usuario) {
        Date agora = new Date();
        String documento = usuario.getCliente() == null ? null : usuario.getCliente().getDocumento();
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("role", usuario.getPerfil().name())
                .claim("documento", documento)
                .issuedAt(agora)
                .expiration(new Date(agora.getTime() + validadeMs))
                .signWith(chave)
                .compact();
    }

    public Claims validarToken(String token) {
        return Jwts.parser().verifyWith(chave).build().parseSignedClaims(token).getPayload();
    }
}
