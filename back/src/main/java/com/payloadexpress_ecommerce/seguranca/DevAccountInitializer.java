package com.payloadexpress_ecommerce.seguranca;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.payloadexpress_ecommerce.modelo.PerfilUsuario;
import com.payloadexpress_ecommerce.modelo.Usuario;
import com.payloadexpress_ecommerce.repositorio.ClienteRepository;
import com.payloadexpress_ecommerce.repositorio.UsuarioRepository;

@Component
@Profile("dev")
public class DevAccountInitializer implements CommandLineRunner {
    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String customerPassword;

    public DevAccountInitializer(UsuarioRepository usuarios, ClienteRepository clientes, PasswordEncoder encoder,
            @Value("${app.demo.admin-email:admin@payloadexpress.com}") String adminEmail,
            @Value("${app.demo.admin-password:admin123}") String adminPassword,
            @Value("${app.demo.customer-password:123456}") String customerPassword) {
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.customerPassword = customerPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!usuarios.existsByEmailIgnoreCase(adminEmail)) {
            usuarios.save(new Usuario("Administrador", adminEmail, encoder.encode(adminPassword), PerfilUsuario.ADMIN, null));
        }
        clientes.findByEmailIgnoreCaseAndAtivoTrue("cliente@payloadexpress.com").ifPresent(cliente -> {
            if (!usuarios.existsByEmailIgnoreCase(cliente.getEmail())) {
                usuarios.save(new Usuario(cliente.getNome(), cliente.getEmail(), encoder.encode(customerPassword),
                        PerfilUsuario.CLIENTE, cliente));
            }
        });
    }
}
