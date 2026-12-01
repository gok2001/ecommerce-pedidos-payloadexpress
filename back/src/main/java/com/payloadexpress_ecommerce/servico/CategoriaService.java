package com.payloadexpress_ecommerce.servico;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import com.payloadexpress_ecommerce.repositorio.CategoriaRepository;
@Service
public class CategoriaService {
    private final CategoriaRepository categorias;
    public CategoriaService(CategoriaRepository categorias) { this.categorias=categorias; }
    @Transactional(readOnly=true) public java.util.List<String> listar() { return categorias.findAll(Sort.by("nome")).stream().map(c -> c.getNome()).toList(); }
}
