package com.payloadexpress_ecommerce.repositorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, String> {
    Page<Pedido> findByClienteEmailIgnoreCase(String email, Pageable pageable);
    java.util.Optional<Pedido> findByNumeroAndClienteEmailIgnoreCase(String numero, String email);
}
