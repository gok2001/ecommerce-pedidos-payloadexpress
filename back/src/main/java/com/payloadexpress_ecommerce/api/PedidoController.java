package com.payloadexpress_ecommerce.api;

import java.net.URI;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.payloadexpress_ecommerce.api.dto.PagamentoRequest;
import com.payloadexpress_ecommerce.api.dto.AtualizarSituacaoPedidoRequest;
import com.payloadexpress_ecommerce.api.dto.PedidoRequest;
import com.payloadexpress_ecommerce.api.dto.PedidoResponse;
import com.payloadexpress_ecommerce.excecao.EstoqueInsuficienteException;
import com.payloadexpress_ecommerce.excecao.PagamentoRecusadoException;
import com.payloadexpress_ecommerce.excecao.PedidoInvalidoException;
import com.payloadexpress_ecommerce.servico.PedidoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {
    private final PedidoService service;
    public PedidoController(PedidoService service) { this.service = service; }

    @GetMapping
    public Page<PedidoResponse> listar(@PageableDefault(size = 20, sort = "data", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.listar(pageable);
    }
    @GetMapping("/meus")
    public Page<PedidoResponse> listarMeus(Authentication authentication,
            @PageableDefault(size = 20, sort = "data", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.listarMeus(authentication.getName(), pageable);
    }
    @GetMapping("/meus/{numero}")
    public PedidoResponse buscarMeu(@PathVariable String numero, Authentication authentication) {
        return service.buscarMeu(numero, authentication.getName());
    }
    @GetMapping("/{numero}") public PedidoResponse buscar(@PathVariable String numero) { return service.buscar(numero); }
    @PostMapping
    public ResponseEntity<PedidoResponse> criar(@Valid @RequestBody PedidoRequest request, Authentication authentication) throws EstoqueInsuficienteException {
        boolean cliente = authentication != null && authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch("ROLE_CLIENTE"::equals);
        PedidoResponse salvo = cliente ? service.criarParaCliente(request, authentication.getName()) : service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{numero}").buildAndExpand(salvo.numero()).toUri();
        return ResponseEntity.created(location).body(salvo);
    }
    @PutMapping("/{numero}")
    public PedidoResponse atualizar(@PathVariable String numero, @Valid @RequestBody PedidoRequest request) throws EstoqueInsuficienteException {
        return service.atualizar(numero, request);
    }
    @PatchMapping("/{numero}/status")
    public PedidoResponse atualizarSituacao(@PathVariable String numero,
            @Valid @RequestBody AtualizarSituacaoPedidoRequest request) throws PedidoInvalidoException {
        return service.atualizarSituacao(numero, request.situacao());
    }
    @DeleteMapping("/{numero}") public ResponseEntity<Void> excluir(@PathVariable String numero) throws PedidoInvalidoException {
        service.excluir(numero); return ResponseEntity.noContent().build();
    }
    @PostMapping("/{numero}/pagamento")
    public PedidoResponse pagar(@PathVariable String numero, @Valid @RequestBody PagamentoRequest request, Authentication authentication)
            throws PedidoInvalidoException, PagamentoRecusadoException {
        boolean cliente = authentication != null && authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch("ROLE_CLIENTE"::equals);
        return cliente
                ? service.pagarSimuladoDoCliente(numero, request.tipo(), request.aprovado(), authentication.getName())
                : service.pagarSimulado(numero, request.tipo(), request.aprovado());
    }
}
