package com.payloadexpress_ecommerce.security;
import org.springframework.stereotype.Component;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.access.AccessDeniedException;
import com.payloadexpress_ecommerce.modelo.Usuario;
import com.payloadexpress_ecommerce.repositorio.UsuarioRepository;
@Component
public class Acesso {
    private final UsuarioRepository usuarios;
    public Acesso(UsuarioRepository usuarios) { this.usuarios=usuarios; }
    public Usuario usuario() {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if (auth==null || !auth.isAuthenticated()) throw new BadCredentialsException("Sessão inválida.");
        return usuarios.findById(auth.getName()).filter(Usuario::isAtivo)
            .orElseThrow(() -> new BadCredentialsException("Sessão inválida ou conta inativa."));
    }
    public boolean admin() {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        return auth!=null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
    public void proprietario(String documento) {
        Usuario u=usuario();
        if (!u.getPerfil().equals("ADMIN") && (u.getCliente()==null || !u.getCliente().getDocumento().equals(documento)))
            throw new AccessDeniedException("Acesso não permitido.");
    }
    public String documento() {
        Usuario u=usuario();
        if(u.getCliente()==null) throw new AccessDeniedException("Esta operação exige uma conta de cliente.");
        return u.getCliente().getDocumento();
    }
}
