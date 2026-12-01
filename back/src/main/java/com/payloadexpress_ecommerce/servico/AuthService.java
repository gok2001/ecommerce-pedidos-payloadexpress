package com.payloadexpress_ecommerce.servico;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.payloadexpress_ecommerce.modelo.*;
import com.payloadexpress_ecommerce.repositorio.*;
import com.payloadexpress_ecommerce.api.dto.*;
@Service
public class AuthService {
    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final PasswordEncoder encoder;
    public AuthService(UsuarioRepository usuarios,ClienteRepository clientes,PasswordEncoder encoder) {
        this.usuarios=usuarios; this.clientes=clientes; this.encoder=encoder;
    }
    @Transactional public UsuarioResponse registrar(RegisterRequest r) {
        String email=r.email().trim().toLowerCase(java.util.Locale.ROOT), cpf=r.cpf().replaceAll("\\D","");
        if(usuarios.findByEmail(email).isPresent() || clientes.findByEmailIgnoreCase(email).isPresent() || clientes.existsById(cpf)) throw new RecursoDuplicadoException("E-mail ou CPF já cadastrado.");
        if(r.senha().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new IllegalArgumentException("Senha deve ter no máximo 72 bytes.");
        Cliente cliente=clientes.save(new Cliente(r.nome(),cpf,email,r.telefone(),null));
        return UsuarioResponse.de(usuarios.save(new Usuario(cliente.getNome(),email,encoder.encode(r.senha()),"CLIENTE",cliente)));
    }
}
