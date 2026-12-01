package com.payloadexpress_ecommerce.repositorio;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Pagamento;
public interface PagamentoRepository extends JpaRepository<Pagamento, String> { java.util.Optional<Pagamento> findByPedidoNumero(String numero); }
