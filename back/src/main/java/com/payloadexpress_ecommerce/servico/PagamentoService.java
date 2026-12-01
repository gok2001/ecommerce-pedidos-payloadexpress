package com.payloadexpress_ecommerce.servico;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import com.payloadexpress_ecommerce.repositorio.PagamentoRepository;
import com.payloadexpress_ecommerce.api.dto.PagamentoResponse;
@Service
public class PagamentoService {
    private final PagamentoRepository pagamentos;
    public PagamentoService(PagamentoRepository pagamentos) { this.pagamentos=pagamentos; }
    @Transactional(readOnly=true) public Page<PagamentoResponse> listar(Pageable pageable) { return pagamentos.findAll(pageable).map(PagamentoResponse::de); }
}
