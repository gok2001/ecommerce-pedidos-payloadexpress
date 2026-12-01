package com.payloadexpress_ecommerce.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, String> {}
