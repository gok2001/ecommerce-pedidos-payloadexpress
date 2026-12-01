package com.payloadexpress_ecommerce.api;

import java.net.URI;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.payloadexpress_ecommerce.api.dto.ClienteRequest;
import com.payloadexpress_ecommerce.api.dto.ClienteResponse;
import com.payloadexpress_ecommerce.servico.ClienteService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/clientes")
public class ClienteController {
    private final ClienteService service;
    private final com.payloadexpress_ecommerce.security.Acesso acesso;
    public ClienteController(ClienteService service, com.payloadexpress_ecommerce.security.Acesso acesso) { this.service = service; this.acesso = acesso; }

    @GetMapping
    public Page<ClienteResponse> listar(@PageableDefault(size = 20, sort = {"nome","documento"}, direction = Sort.Direction.ASC) Pageable pageable) {
        return service.listar(pageable);
    }
    @GetMapping("/{documento}") public ClienteResponse buscar(@PathVariable String documento) { acesso.proprietario(documento); return service.buscar(documento); }
    @PostMapping
    public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody ClienteRequest request) {
        ClienteResponse salvo = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{documento}").buildAndExpand(salvo.documento()).toUri();
        return ResponseEntity.created(location).body(salvo);
    }
    @PutMapping("/{documento}")
    public ClienteResponse atualizar(@PathVariable String documento, @Valid @RequestBody ClienteRequest request) {
        acesso.proprietario(documento); return service.atualizar(documento, request);
    }
    @DeleteMapping("/{documento}") public ResponseEntity<Void> excluir(@PathVariable String documento) {
        service.excluir(documento); return ResponseEntity.noContent().build();
    }
}
