package com.payloadexpress_ecommerce.repositorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Pagamento;

public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {
    Page<Pagamento> findAllByOrderByDataHoraDesc(Pageable pageable);
}
