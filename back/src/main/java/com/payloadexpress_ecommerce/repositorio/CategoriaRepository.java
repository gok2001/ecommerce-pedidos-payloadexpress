package com.payloadexpress_ecommerce.repositorio;
import org.springframework.data.jpa.repository.JpaRepository;
import com.payloadexpress_ecommerce.modelo.Categoria;
public interface CategoriaRepository extends JpaRepository<Categoria, String> { java.util.Optional<Categoria> findByNomeIgnoreCase(String nome); }
