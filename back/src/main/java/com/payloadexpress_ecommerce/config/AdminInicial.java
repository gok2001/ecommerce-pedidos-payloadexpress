package com.payloadexpress_ecommerce.config;
import org.springframework.stereotype.Component;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.payloadexpress_ecommerce.repositorio.UsuarioRepository;
import com.payloadexpress_ecommerce.modelo.Usuario;
@Component
public class AdminInicial implements ApplicationRunner {
    private final UsuarioRepository usuarios; private final PasswordEncoder encoder; private final String email,password;
    public AdminInicial(UsuarioRepository usuarios,PasswordEncoder encoder,@Value("${app.admin.email:}") String email,@Value("${app.admin.password:}") String password) {
        this.usuarios=usuarios; this.encoder=encoder; this.email=email.trim().toLowerCase(java.util.Locale.ROOT); this.password=password;
    }
    @Override public void run(ApplicationArguments args) {
        if(email.isBlank()) return;
        var existente=usuarios.findByEmail(email);
        if(existente.isPresent()) {
            if(!existente.get().getPerfil().equals("ADMIN")) throw new IllegalArgumentException("ADMIN_EMAIL já pertence a uma conta de cliente.");
            return;
        }
        if(!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw new IllegalArgumentException("ADMIN_EMAIL inválido.");
        if(password.isBlank() || password.length()<8 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new IllegalArgumentException("ADMIN_PASSWORD deve ter 8 caracteres a 72 bytes.");
        usuarios.save(new Usuario("Administrador",email,encoder.encode(password),"ADMIN",null));
    }
}
