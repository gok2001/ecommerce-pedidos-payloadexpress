package com.payloadexpress_ecommerce.api;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import com.payloadexpress_ecommerce.servico.PagamentoService;
import com.payloadexpress_ecommerce.api.dto.PagamentoResponse;
@RestController @RequestMapping("/api/v1/pagamentos")
public class PagamentoController {
    private final PagamentoService pagamentos;
    public PagamentoController(PagamentoService pagamentos) { this.pagamentos=pagamentos; }
    @GetMapping
    public Page<PagamentoResponse> listar(@PageableDefault(size=20,sort={"criadoEm","id"},direction=Sort.Direction.DESC) Pageable pageable) {
        return pagamentos.listar(pageable);
    }
}
