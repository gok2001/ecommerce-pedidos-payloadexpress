package com.payloadexpress_ecommerce.api;
import java.net.URI;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.payloadexpress_ecommerce.api.dto.*;
import com.payloadexpress_ecommerce.servico.PedidoService;
@RestController @RequestMapping("/api/v1/pedidos")
public class PedidoController {
    private final PedidoService service;
    public PedidoController(PedidoService service) { this.service=service; }
    @GetMapping public Page<PedidoResponse> listar(@PageableDefault(size=20,sort={"criadoEm","numero"},direction=Sort.Direction.DESC) Pageable pageable) { return service.listar(pageable); }
    @GetMapping("/meus") public Page<PedidoResponse> meus(@PageableDefault(size=20,sort={"criadoEm","numero"},direction=Sort.Direction.DESC) Pageable pageable) { return service.meus(pageable); }
    @GetMapping("/{numero}") public PedidoResponse buscar(@PathVariable String numero) { return service.buscarAutorizado(numero); }
    @PostMapping public ResponseEntity<PedidoResponse> criar(@Valid @RequestBody CheckoutRequest req,
        @RequestHeader(value="Idempotency-Key",required=false) String chave) throws Exception {
        var pedido=service.checkout(req,chave);
        return ResponseEntity.created(URI.create("/api/v1/pedidos/"+pedido.numero())).body(pedido);
    }
    @PatchMapping("/{numero}") public PedidoResponse status(@PathVariable String numero,@Valid @RequestBody StatusPedidoRequest req) throws Exception { return service.alterarStatus(numero,req.status()); }
}
