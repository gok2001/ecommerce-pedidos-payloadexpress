package com.payloadexpress_ecommerce.repositorio;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.MovimentacaoEstoque;
public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Long> {  }
