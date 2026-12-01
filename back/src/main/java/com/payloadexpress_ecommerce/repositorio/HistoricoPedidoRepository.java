package com.payloadexpress_ecommerce.repositorio;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.HistoricoPedido;
public interface HistoricoPedidoRepository extends JpaRepository<HistoricoPedido, Long> {  }
