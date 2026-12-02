package com.payloadexpress_ecommerce.repositorio;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import com.payloadexpress_ecommerce.modelo.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    @EntityGraph(attributePaths = "cliente")
    Optional<Usuario> findByEmailIgnoreCaseAndAtivoTrue(String email);
    boolean existsByEmailIgnoreCase(String email);
}
