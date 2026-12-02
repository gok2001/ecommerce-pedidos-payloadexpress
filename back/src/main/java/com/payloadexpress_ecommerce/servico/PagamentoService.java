package com.payloadexpress_ecommerce.servico;

import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.payloadexpress_ecommerce.api.dto.PagamentoResponse;
import com.payloadexpress_ecommerce.modelo.Pagamento;
import com.payloadexpress_ecommerce.modelo.Pedido;
import com.payloadexpress_ecommerce.repositorio.PagamentoRepository;
import com.payloadexpress_ecommerce.repositorio.PedidoRepository;

@Service
public class PagamentoService {
    private final PagamentoRepository pagamentos;
    private final PedidoRepository pedidos;
    public PagamentoService(PagamentoRepository pagamentos, PedidoRepository pedidos) {
        this.pagamentos = pagamentos;
        this.pedidos = pedidos;
    }

    @Transactional(readOnly = true)
    public Page<PagamentoResponse> listar(Pageable pageable) {
        return pagamentos.findAllByOrderByDataHoraDesc(pageable).map(PagamentoService::resposta);
    }

    @Transactional
    public void registrarTentativa(String numeroPedido, String tipo, BigDecimal valor,
            String situacao, String comprovante) {
        Pedido pedido = pedidos.findById(numeroPedido)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado: " + numeroPedido));
        pagamentos.save(new Pagamento(pedido, tipo, situacao, valor, comprovante));
    }

    private static PagamentoResponse resposta(Pagamento pagamento) {
        return new PagamentoResponse(pagamento.getId(), pagamento.getPedido().getNumero(),
                pagamento.getTipo(), pagamento.getSituacao(), pagamento.getValor(),
                pagamento.getComprovante(), pagamento.getDataHora());
    }
}
