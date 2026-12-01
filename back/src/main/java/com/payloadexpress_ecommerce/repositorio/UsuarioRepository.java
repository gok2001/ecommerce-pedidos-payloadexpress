package com.payloadexpress_ecommerce.repositorio;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import com.payloadexpress_ecommerce.modelo.Usuario;
public interface UsuarioRepository extends JpaRepository<Usuario, String> {
    Optional<Usuario> findByEmail(String email);
    Optional<Usuario> findByClienteDocumento(String documento);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> bloquear(String id);
}
