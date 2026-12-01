package com.payloadexpress_ecommerce.api;
import org.springframework.web.bind.annotation.*;
import com.payloadexpress_ecommerce.servico.CategoriaService;
@RestController @RequestMapping("/api/v1/categorias")
public class CategoriaController {
    private final CategoriaService categorias;
    public CategoriaController(CategoriaService categorias) { this.categorias=categorias; }
    @GetMapping public java.util.List<String> listar() { return categorias.listar(); }
}
