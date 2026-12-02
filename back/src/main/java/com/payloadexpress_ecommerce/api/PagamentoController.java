package com.payloadexpress_ecommerce.api;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.payloadexpress_ecommerce.api.dto.PagamentoResponse;
import com.payloadexpress_ecommerce.servico.PagamentoService;

@RestController
@RequestMapping("/api/v1/pagamentos")
public class PagamentoController {
    private final PagamentoService service;
    public PagamentoController(PagamentoService service) { this.service = service; }

    @GetMapping
    public Page<PagamentoResponse> listar(@PageableDefault(size = 50, sort = "dataHora", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.listar(pageable);
    }
}
