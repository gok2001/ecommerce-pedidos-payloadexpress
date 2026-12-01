package com.payloadexpress_ecommerce.repositorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Produto;

public interface ProdutoRepository extends JpaRepository<Produto, String>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Produto> {
    Page<Produto> findByAtivoTrue(Pageable pageable);
    java.util.Optional<Produto> findByCodigoAndAtivoTrue(String codigo);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from Produto p where p.codigo = :codigo")
    java.util.Optional<Produto> bloquear(String codigo);
}
