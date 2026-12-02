package com.payloadexpress_ecommerce.repositorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, String> {
    Page<Cliente> findByAtivoTrue(Pageable pageable);
    java.util.Optional<Cliente> findByDocumentoAndAtivoTrue(String documento);
    java.util.Optional<Cliente> findByEmailIgnoreCaseAndAtivoTrue(String email);
    boolean existsByEmailIgnoreCase(String email);
}
