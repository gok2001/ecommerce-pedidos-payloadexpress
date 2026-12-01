package com.payloadexpress_ecommerce.repositorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Produto;

public interface ProdutoRepository extends JpaRepository<Produto, String> {
    Page<Produto> findByAtivoTrue(Pageable pageable);
    java.util.Optional<Produto> findByCodigoAndAtivoTrue(String codigo);
}
