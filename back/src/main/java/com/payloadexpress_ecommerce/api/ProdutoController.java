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
    private final com.payloadexpress_ecommerce.security.Acesso acesso;
    public ProdutoController(ProdutoService service, com.payloadexpress_ecommerce.security.Acesso acesso) { this.service = service; this.acesso = acesso; }

    @GetMapping
    public Page<ProdutoResponse> listar(@PageableDefault(size = 20, sort = "codigo", direction = Sort.Direction.ASC) Pageable pageable, @RequestParam(required=false) String nome, @RequestParam(required=false) String categoria, @RequestParam(required=false) Boolean ativo) {
        return service.listar(pageable, nome, categoria, acesso.admin() ? ativo : true);
    }
    @GetMapping("/{codigo}") public ProdutoResponse buscar(@PathVariable String codigo) { return service.buscar(codigo, acesso.admin()); }
    @PostMapping
    public ResponseEntity<ProdutoResponse> criar(@Valid @RequestBody ProdutoRequest request) {
        ProdutoResponse salvo = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{codigo}").buildAndExpand(salvo.codigo()).toUri();
        return ResponseEntity.created(location).body(salvo);
    }
    @PutMapping("/{codigo}")
    public ProdutoResponse atualizar(@PathVariable String codigo, @Valid @RequestBody ProdutoRequest request) {
        if(request.versao()==null) throw new IllegalArgumentException("Informe a versão atual do produto para editar.");
        return service.atualizar(codigo, request);
    }
    @DeleteMapping("/{codigo}") public ResponseEntity<Void> excluir(@PathVariable String codigo) {
        service.excluir(codigo); return ResponseEntity.noContent().build();
    }
}
