package com.payloadexpress_ecommerce.repositorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, String> {
    java.util.Optional<Cliente> findByEmailIgnoreCase(String email);
    Page<Cliente> findByAtivoTrue(Pageable pageable);
    java.util.Optional<Cliente> findByDocumentoAndAtivoTrue(String documento);
}
