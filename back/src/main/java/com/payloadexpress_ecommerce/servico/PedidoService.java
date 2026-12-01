package com.payloadexpress_ecommerce.servico;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.payloadexpress_ecommerce.api.dto.ItemPedidoRequest;
import com.payloadexpress_ecommerce.api.dto.ItemPedidoResponse;
import com.payloadexpress_ecommerce.api.dto.PedidoRequest;
import com.payloadexpress_ecommerce.api.dto.PedidoResponse;
import com.payloadexpress_ecommerce.excecao.EstoqueInsuficienteException;
import com.payloadexpress_ecommerce.excecao.PagamentoRecusadoException;
import com.payloadexpress_ecommerce.excecao.PedidoInvalidoException;
import com.payloadexpress_ecommerce.modelo.Cliente;
import com.payloadexpress_ecommerce.modelo.Pedido;
import com.payloadexpress_ecommerce.modelo.ProcessadorPagamento;
import com.payloadexpress_ecommerce.modelo.Produto;
import com.payloadexpress_ecommerce.modelo.SituacaoPedido;
import com.payloadexpress_ecommerce.repositorio.ClienteRepository;
import com.payloadexpress_ecommerce.repositorio.PedidoRepository;
import com.payloadexpress_ecommerce.repositorio.ProdutoRepository;

@Service
public class PedidoService {
    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final ProdutoRepository produtos;

    public PedidoService(PedidoRepository pedidos, ClienteRepository clientes, ProdutoRepository produtos) {
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.produtos = produtos;
    }

    @Transactional(readOnly = true)
    public Page<PedidoResponse> listar(Pageable pageable) { return pedidos.findAll(pageable).map(PedidoService::resposta); }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(String numero) { return resposta(obter(numero)); }

    @Transactional(rollbackFor = Exception.class)
    public PedidoResponse criar(PedidoRequest req) throws EstoqueInsuficienteException {
        if (pedidos.existsById(req.numero())) throw new RecursoDuplicadoException("Já existe pedido com esse número.");
        Cliente cliente = obterCliente(req.documentoCliente());
        Pedido pedido = new Pedido(req.numero(), cliente, req.data(), SituacaoPedido.PENDENTE);
        adicionarItens(pedido, req.itens());
        return resposta(pedidos.save(pedido));
    }

    @Transactional(rollbackFor = Exception.class)
    public PedidoResponse atualizar(String numero, PedidoRequest req) throws EstoqueInsuficienteException {
        Pedido pedido = obter(numero);
        if (!numero.equals(req.numero())) throw new IllegalArgumentException("O número da URL deve corresponder ao número do corpo.");
        Cliente cliente = obterCliente(req.documentoCliente());
        List<Produto> produtosAnteriores = pedido.getListaDeItens().stream().map(i -> i.getProduto()).toList();
        pedido.limparItensParaEdicao();
        produtos.saveAll(produtosAnteriores);
        pedido.atualizarCabecalho(cliente, req.data());
        adicionarItens(pedido, req.itens());
        return resposta(pedidos.save(pedido));
    }

    @Transactional(rollbackFor = Exception.class)
    public void excluir(String numero) throws PedidoInvalidoException {
        Pedido pedido = obter(numero);
        pedido.cancelar();
        for (var item : pedido.getListaDeItens()) produtos.save(item.getProduto());
        pedidos.delete(pedido);
    }

    @Transactional(rollbackFor = Exception.class)
    public PedidoResponse pagar(String numero, ProcessadorPagamento processador)
            throws PedidoInvalidoException, PagamentoRecusadoException {
        Pedido pedido = obter(numero);
        pedido.pagar(processador);
        return resposta(pedidos.save(pedido));
    }

    @Transactional(rollbackFor = Exception.class)
    public PedidoResponse pagarSimulado(String numero, String tipo, boolean aprovado)
            throws PedidoInvalidoException, PagamentoRecusadoException {
        ProcessadorPagamento gateway = new ProcessadorPagamento() {
            private String comprovante;
            @Override public boolean processar(BigDecimal valor) {
                if (aprovado) comprovante = tipo.toUpperCase() + "-" + java.util.UUID.randomUUID();
                return aprovado;
            }
            @Override public String getComprovante() { return comprovante; }
            @Override public String getDescricao() { return tipo.toUpperCase(); }
        };
        return pagar(numero, gateway);
    }

    private void adicionarItens(Pedido pedido, List<ItemPedidoRequest> itens) throws EstoqueInsuficienteException {
        for (ItemPedidoRequest item : itens) {
            Produto produto = produtos.findByCodigoAndAtivoTrue(item.codigoProduto())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + item.codigoProduto()));
            pedido.adicionarItem(produto, item.quantidade());
            produtos.save(produto);
        }
    }

    private Pedido obter(String numero) {
        return pedidos.findById(numero).orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado: " + numero));
    }

    private Cliente obterCliente(String documento) {
        return clientes.findByDocumentoAndAtivoTrue(documento.replaceAll("\\D", ""))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado."));
    }

    private static PedidoResponse resposta(Pedido p) {
        List<ItemPedidoResponse> itens = p.getListaDeItens().stream().map(i ->
                new ItemPedidoResponse(i.getProduto().getCodigo(), i.getProduto().getNome(),
                        i.getQuantidade(), i.getPrecoPraticado(), i.calcularSubtotal())).toList();
        return new PedidoResponse(p.getNumero(), p.getCliente().getDocumento(), p.getData(),
                p.getSituacaoPedido(), p.getSituacaoPagamento(), p.getComprovante(),
                p.calcularValorTotal(), itens);
    }
}
