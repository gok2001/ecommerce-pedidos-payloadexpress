package com.payloadexpress_ecommerce.servico;

import java.math.BigDecimal;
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
import com.payloadexpress_ecommerce.modelo.SituacaoPagamento;
import com.payloadexpress_ecommerce.repositorio.ClienteRepository;
import com.payloadexpress_ecommerce.repositorio.PedidoRepository;
import com.payloadexpress_ecommerce.repositorio.ProdutoRepository;

@Service
public class PedidoService {
    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final ProdutoRepository produtos;
    private final PagamentoService pagamentos;

    public PedidoService(PedidoRepository pedidos, ClienteRepository clientes, ProdutoRepository produtos, PagamentoService pagamentos) {
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.produtos = produtos;
        this.pagamentos = pagamentos;
    }

    @Transactional(readOnly = true)
    public Page<PedidoResponse> listar(Pageable pageable) { return pedidos.findAll(pageable).map(PedidoService::resposta); }

    @Transactional(readOnly = true)
    public Page<PedidoResponse> listarMeus(String email, Pageable pageable) {
        return pedidos.findByClienteEmailIgnoreCase(email, pageable).map(PedidoService::resposta);
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscarMeu(String numero, String email) {
        Pedido pedido = pedidos.findByNumeroAndClienteEmailIgnoreCase(numero, email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado."));
        return resposta(pedido);
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(String numero) { return resposta(obter(numero)); }

    @Transactional(rollbackFor = Exception.class)
    public PedidoResponse criar(PedidoRequest req) throws EstoqueInsuficienteException {
        return criarComCliente(req, obterCliente(req.documentoCliente()));
    }

    @Transactional(rollbackFor = Exception.class)
    public PedidoResponse criarParaCliente(PedidoRequest req, String email) throws EstoqueInsuficienteException {
        Cliente cliente = clientes.findByEmailIgnoreCaseAndAtivoTrue(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cadastro do cliente autenticado não foi encontrado."));
        if (!cliente.getDocumento().equals(req.documentoCliente().replaceAll("\\D", ""))) {
            throw new IllegalArgumentException("O CPF informado não corresponde ao usuário autenticado.");
        }
        return criarComCliente(req, cliente);
    }

    private PedidoResponse criarComCliente(PedidoRequest req, Cliente cliente) throws EstoqueInsuficienteException {
        if (pedidos.existsById(req.numero())) throw new RecursoDuplicadoException("Já existe pedido com esse número.");
        Pedido pedido = new Pedido(req.numero(), cliente, req.data(), SituacaoPedido.PENDENTE);
        if (req.enderecoEntrega() != null && !req.enderecoEntrega().isBlank()) pedido.definirEnderecoEntrega(req.enderecoEntrega());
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
        if (req.enderecoEntrega() != null && !req.enderecoEntrega().isBlank()) pedido.definirEnderecoEntrega(req.enderecoEntrega());
        adicionarItens(pedido, req.itens());
        return resposta(pedidos.save(pedido));
    }

    @Transactional(rollbackFor = Exception.class)
    public PedidoResponse atualizarSituacao(String numero, String situacao) throws PedidoInvalidoException {
        Pedido pedido = obter(numero);
        SituacaoPedido destino;
        try {
            destino = SituacaoPedido.valueOf(situacao.trim().toUpperCase());
        } catch (RuntimeException erro) {
            throw new IllegalArgumentException("Situação inválida. Use PENDENTE, PROCESSANDO, ENVIADO, ENTREGUE ou CANCELADO.");
        }

        switch (destino) {
            case ENVIADO -> pedido.marcarComoEnviado();
            case ENTREGUE -> pedido.marcarComoEntregue();
            case CANCELADO -> {
                pedido.cancelar();
                pedido.getListaDeItens().forEach(item -> produtos.save(item.getProduto()));
            }
            case PROCESSANDO -> {
                if (pedido.getSituacaoPedido() != SituacaoPedido.PROCESSANDO) {
                    throw new PedidoInvalidoException("a situação PROCESSANDO é definida pelo pagamento aprovado.");
                }
            }
            case PENDENTE -> {
                if (pedido.getSituacaoPedido() != SituacaoPedido.PENDENTE) {
                    throw new PedidoInvalidoException("não é permitido retornar um pedido para PENDENTE.");
                }
            }
        }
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

    @Transactional(noRollbackFor = PagamentoRecusadoException.class)
    public PedidoResponse pagarSimulado(String numero, String tipo, boolean aprovado)
            throws PedidoInvalidoException, PagamentoRecusadoException {
        String metodo = tipo == null ? "" : tipo.trim().toUpperCase();
        if (!List.of("PIX", "CARTAO", "BOLETO").contains(metodo)) {
            throw new IllegalArgumentException("Forma de pagamento inválida. Use PIX, CARTAO ou BOLETO.");
        }
        Pedido pedido = obter(numero);
        BigDecimal valor = pedido.calcularValorTotal();

        if ("BOLETO".equals(metodo) && !aprovado) {
            pedido.registrarPagamentoPendente(metodo);
            Pedido salvo = pedidos.save(pedido);
            pagamentos.registrarTentativa(numero, metodo, valor, "PENDENTE", null);
            return resposta(salvo);
        }

        ProcessadorPagamento gateway = new ProcessadorPagamento() {
            private String comprovante;
            @Override public boolean processar(BigDecimal total) {
                if (aprovado) comprovante = metodo + "-" + java.util.UUID.randomUUID();
                return aprovado;
            }
            @Override public String getComprovante() { return comprovante; }
            @Override public String getDescricao() { return metodo; }
        };

        try {
            pedido.pagar(gateway);
            Pedido salvo = pedidos.save(pedido);
            pagamentos.registrarTentativa(numero, metodo, valor, "APROVADO", pedido.getComprovante());
            return resposta(salvo);
        } catch (PagamentoRecusadoException erro) {
            pagamentos.registrarTentativa(numero, metodo, valor, "REPROVADO", null);
            throw erro;
        }
    }

    @Transactional(noRollbackFor = PagamentoRecusadoException.class)
    public PedidoResponse pagarSimuladoDoCliente(String numero, String tipo, boolean aprovado, String email)
            throws PedidoInvalidoException, PagamentoRecusadoException {
        Pedido pedido = pedidos.findByNumeroAndClienteEmailIgnoreCase(numero, email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado."));
        return pagarSimulado(pedido.getNumero(), tipo, aprovado);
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
                p.calcularValorTotal(), itens, p.getTipoPagamento(), p.getEnderecoEntrega());
    }
}
