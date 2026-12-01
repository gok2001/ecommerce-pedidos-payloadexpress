package com.payloadexpress_ecommerce.api;

import java.net.URI;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.payloadexpress_ecommerce.api.dto.ProdutoRequest;
import com.payloadexpress_ecommerce.api.dto.ProdutoResponse;
import com.payloadexpress_ecommerce.servico.ProdutoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/produtos")
public class ProdutoController {
    private final ProdutoService service;
    public ProdutoController(ProdutoService service) { this.service = service; }

    @GetMapping
    public Page<ProdutoResponse> listar(@PageableDefault(size = 20, sort = "codigo", direction = Sort.Direction.ASC) Pageable pageable) {
        return service.listar(pageable);
    }
    @GetMapping("/{codigo}") public ProdutoResponse buscar(@PathVariable String codigo) { return service.buscar(codigo); }
    @PostMapping
    public ResponseEntity<ProdutoResponse> criar(@Valid @RequestBody ProdutoRequest request) {
        ProdutoResponse salvo = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{codigo}").buildAndExpand(salvo.codigo()).toUri();
        return ResponseEntity.created(location).body(salvo);
    }
    @PutMapping("/{codigo}")
    public ProdutoResponse atualizar(@PathVariable String codigo, @Valid @RequestBody ProdutoRequest request) {
        return service.atualizar(codigo, request);
    }
    @DeleteMapping("/{codigo}") public ResponseEntity<Void> excluir(@PathVariable String codigo) {
        service.excluir(codigo); return ResponseEntity.noContent().build();
    }
}
