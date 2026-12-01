package com.payloadexpress_ecommerce;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.payloadexpress_ecommerce.config.AdminInicial;
import com.payloadexpress_ecommerce.modelo.Usuario;
import com.payloadexpress_ecommerce.repositorio.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
class AdminInicialTest {
    private final UsuarioRepository usuarios=mock(UsuarioRepository.class);
    private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
    @Test void semConfiguracaoNaoCriaConta() {
        new AdminInicial(usuarios,encoder,"","").run(null);
        verifyNoInteractions(usuarios);
    }
    @Test void criaSomenteAdminComSenhaHashENormalizaEmail() {
        when(usuarios.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        new AdminInicial(usuarios,encoder," ADMIN@example.com ","SenhaSegura123").run(null);
        var captor=org.mockito.ArgumentCaptor.forClass(Usuario.class);verify(usuarios).save(captor.capture());
        assertEquals("ADMIN",captor.getValue().getPerfil());assertEquals("admin@example.com",captor.getValue().getEmail());
        assertTrue(encoder.matches("SenhaSegura123",captor.getValue().getSenhaHash()));
    }
    @Test void naoPromoveContaDeClienteExistente() {
        when(usuarios.findByEmail("cliente@example.com")).thenReturn(Optional.of(new Usuario("Cliente","cliente@example.com","hash","CLIENTE",null)));
        assertThrows(IllegalArgumentException.class,() -> new AdminInicial(usuarios,encoder,"cliente@example.com","SenhaSegura123").run(null));
        verify(usuarios,never()).save(any());
    }
    @Test void rejeitaEmailESenhaInvalidos() {
        when(usuarios.findByEmail(any())).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,() -> new AdminInicial(usuarios,encoder,"invalido","SenhaSegura123").run(null));
        assertThrows(IllegalArgumentException.class,() -> new AdminInicial(usuarios,encoder,"admin@example.com","        ").run(null));
        assertThrows(IllegalArgumentException.class,() -> new AdminInicial(usuarios,encoder,"admin@example.com","á".repeat(40)).run(null));
        verify(usuarios,never()).save(any());
    }
    @Test void naoRedefineSenhaDeAdminExistente() {
        when(usuarios.findByEmail("admin@example.com")).thenReturn(Optional.of(new Usuario("Admin","admin@example.com","hash","ADMIN",null)));
        new AdminInicial(usuarios,encoder,"admin@example.com","").run(null);
        verify(usuarios,never()).save(any());
    }
}
