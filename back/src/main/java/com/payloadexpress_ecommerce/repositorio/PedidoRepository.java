package com.payloadexpress_ecommerce.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, String> {
    org.springframework.data.domain.Page<Pedido> findByClienteDocumento(String documento, org.springframework.data.domain.Pageable pageable);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Pedido p where p.numero = :numero")
    java.util.Optional<Pedido> bloquear(String numero);
}
