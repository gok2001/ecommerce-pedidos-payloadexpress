package com.payloadexpress_ecommerce.servico;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.payloadexpress_ecommerce.api.dto.AuthResponse;
import com.payloadexpress_ecommerce.api.dto.LoginRequest;
import com.payloadexpress_ecommerce.api.dto.RegistroRequest;
import com.payloadexpress_ecommerce.api.dto.UsuarioResponse;
import com.payloadexpress_ecommerce.modelo.Cliente;
import com.payloadexpress_ecommerce.modelo.PerfilUsuario;
import com.payloadexpress_ecommerce.modelo.Usuario;
import com.payloadexpress_ecommerce.repositorio.ClienteRepository;
import com.payloadexpress_ecommerce.repositorio.UsuarioRepository;
import com.payloadexpress_ecommerce.seguranca.JwtService;

@Service
public class AuthService {
    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarios, ClienteRepository clientes,
            PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest request) {
        String documento = request.documento().replaceAll("\\D", "");
        String email = request.email().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email) || clientes.existsByEmailIgnoreCase(email) || clientes.existsById(documento)) {
            throw new RecursoDuplicadoException("Este e-mail ou CPF já está cadastrado.");
        }
        Cliente cliente = clientes.save(new Cliente(request.nome(), documento, email,
                request.telefone(), request.endereco()));
        Usuario usuario = usuarios.save(new Usuario(cliente.getNome(), email,
                passwordEncoder.encode(request.senha()), PerfilUsuario.CLIENTE, cliente));
        return resposta(usuario);
    }

    @Transactional(readOnly = true)
    public AuthResponse autenticar(LoginRequest request) {
        Usuario usuario = usuarios.findByEmailIgnoreCaseAndAtivoTrue(request.email().trim())
                .orElseThrow(() -> new CredenciaisInvalidasException());
        if (!passwordEncoder.matches(request.senha(), usuario.getSenhaHash())
                || (usuario.getCliente() != null && !usuario.getCliente().isAtivo())) {
            throw new CredenciaisInvalidasException();
        }
        return resposta(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse perfil(String email) {
        Usuario usuario = usuarios.findByEmailIgnoreCaseAndAtivoTrue(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        return usuarioResponse(usuario);
    }

    private AuthResponse resposta(Usuario usuario) {
        return new AuthResponse(jwtService.gerarToken(usuario), "Bearer", usuarioResponse(usuario));
    }

    private static UsuarioResponse usuarioResponse(Usuario usuario) {
        Cliente cliente = usuario.getCliente();
        return new UsuarioResponse(usuario.getId(), usuario.getNome(),
                cliente == null ? null : cliente.getDocumento(), usuario.getEmail(),
                cliente == null ? null : cliente.getTelefone(),
                cliente == null ? null : cliente.getEndereco(), usuario.getPerfil().name());
    }
}
