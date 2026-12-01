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
import com.payloadexpress_ecommerce.repositorio.ClienteRepository;
import com.payloadexpress_ecommerce.repositorio.PedidoRepository;
import com.payloadexpress_ecommerce.repositorio.ProdutoRepository;

@Service
public class PedidoService {
    private final PedidoRepository pedidos;
    private final ClienteRepository clientes;
    private final ProdutoRepository produtos;
    private final com.payloadexpress_ecommerce.repositorio.UsuarioRepository usuarios;
    private final com.payloadexpress_ecommerce.repositorio.PagamentoRepository pagamentos;
    private final com.payloadexpress_ecommerce.repositorio.MovimentacaoEstoqueRepository movimentos;
    private final com.payloadexpress_ecommerce.repositorio.HistoricoPedidoRepository historicos;
    private final com.payloadexpress_ecommerce.repositorio.CheckoutIdempotenciaRepository idempotencias;
    private final com.payloadexpress_ecommerce.security.Acesso acesso;

    public PedidoService(PedidoRepository pedidos, ClienteRepository clientes, ProdutoRepository produtos, com.payloadexpress_ecommerce.repositorio.UsuarioRepository usuarios,
            com.payloadexpress_ecommerce.repositorio.PagamentoRepository pagamentos,
            com.payloadexpress_ecommerce.repositorio.MovimentacaoEstoqueRepository movimentos,
            com.payloadexpress_ecommerce.repositorio.HistoricoPedidoRepository historicos,
            com.payloadexpress_ecommerce.repositorio.CheckoutIdempotenciaRepository idempotencias, com.payloadexpress_ecommerce.security.Acesso acesso) {
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.produtos = produtos; this.usuarios=usuarios; this.pagamentos=pagamentos;
        this.movimentos=movimentos; this.historicos=historicos; this.idempotencias=idempotencias; this.acesso=acesso;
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
        historicos.save(new com.payloadexpress_ecommerce.modelo.HistoricoPedido(pedido));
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

    @Transactional(readOnly=true)
    public Page<PedidoResponse> meus(org.springframework.data.domain.Pageable pageable) {
        return pedidos.findByClienteDocumento(acesso.documento(),pageable).map(PedidoService::resposta);
    }

    @Transactional(readOnly=true)
    public PedidoResponse buscarAutorizado(String numero) {
        Pedido p=obter(numero); acesso.proprietario(p.getCliente().getDocumento()); return resposta(p);
    }

    @Transactional(rollbackFor=Exception.class, isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public PedidoResponse checkout(com.payloadexpress_ecommerce.api.dto.CheckoutRequest req,String chave) throws Exception {
        try { if(!java.util.UUID.fromString(chave).toString().equals(chave)) throw new IllegalArgumentException(); }
        catch(Exception e) { throw new IllegalArgumentException("Idempotency-Key deve ser um UUID válido."); }
        // Serialize checkouts per user before inspecting the unique persisted key.
        var usuario=usuarios.bloquear(acesso.usuario().getId()).orElseThrow();
        if(!usuario.isAtivo() || usuario.getCliente()==null) throw new org.springframework.security.access.AccessDeniedException("Cliente inativo.");
        var quantidades=new java.util.TreeMap<String,Integer>();
        for(var item:req.itens()) quantidades.merge(item.produtoId(),item.quantidade(),Math::addExact);
        String canonico=new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(java.util.List.of(req.endereco().trim(),req.formaPagamento(),quantidades));
        String hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(canonico.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        var anterior=idempotencias.buscar(usuario.getId(),chave);
        if(anterior.isPresent()) {
            if(!hash.equals(anterior.get().conteudo())) throw new RecursoDuplicadoException("Chave de idempotência já usada com outro conteúdo.");
            return resposta(obter(anterior.get().pedidoNumero()));
        }
        var bloqueados=new java.util.LinkedHashMap<String,Produto>();
        for(var item:quantidades.entrySet()) {
            Produto p=produtos.bloquear(item.getKey()).orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: "+item.getKey()));
            if(!p.isAtivo()) throw new IllegalStateException("Produto inativo: "+p.getNome());
            if(!p.temEstoqueDisponivel(item.getValue())) throw new EstoqueInsuficienteException(p,item.getValue());
            bloqueados.put(item.getKey(),p);
        }
        Pedido pedido=new Pedido(java.util.UUID.randomUUID().toString(),usuario.getCliente(),java.time.LocalDate.now(java.time.ZoneOffset.UTC).toString(),SituacaoPedido.PENDENTE);
        for(var item:quantidades.entrySet()) pedido.adicionarItem(bloqueados.get(item.getKey()),item.getValue());
        pedido.registrarCheckout(req.endereco().trim(),req.formaPagamento().name());
        pedido = pedidos.saveAndFlush(pedido);
        historicos.save(new com.payloadexpress_ecommerce.modelo.HistoricoPedido(pedido));
        var pagamento=new com.payloadexpress_ecommerce.modelo.Pagamento(pedido,req.formaPagamento().name());
        pagamentos.save(pagamento);
        if(!req.formaPagamento().name().equals("BOLETO")) {
            pedido.pagar(simulador(pagamento)); historicos.save(new com.payloadexpress_ecommerce.modelo.HistoricoPedido(pedido));
        }
        for(var item:quantidades.entrySet()) movimentos.save(new com.payloadexpress_ecommerce.modelo.MovimentacaoEstoque(item.getKey(),pedido.getNumero(),"SAIDA",item.getValue()));
        idempotencias.salvar(usuario.getId(),chave,hash,pedido.getNumero());
        return resposta(pedido);
    }

    @Transactional(rollbackFor=Exception.class)
    public PedidoResponse alterarStatus(String numero,SituacaoPedido status) throws Exception {
        Pedido p=pedidos.bloquear(numero).orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado."));
        if(status==p.getSituacaoPedido()) return resposta(p);
        switch(status) {
            case PROCESSANDO -> {
                var pagamento=pagamentos.findByPedidoNumero(numero).orElseThrow(() -> new IllegalStateException("Pedido legado sem pagamento registrado."));
                pagamento.aprovar(); p.pagar(simulador(pagamento));
            }
            case ENVIADO -> p.marcarComoEnviado();
            case ENTREGUE -> p.marcarComoEntregue();
            case CANCELADO -> {
                p.getListaDeItens().stream().map(i -> i.getProduto().getCodigo()).distinct().sorted().forEach(codigo -> produtos.bloquear(codigo).orElseThrow());
                p.cancelar();
                pagamentos.findByPedidoNumero(numero).ifPresent(pg -> pg.cancelar());
                for(var item:p.getListaDeItens()) movimentos.save(new com.payloadexpress_ecommerce.modelo.MovimentacaoEstoque(item.getProduto().getCodigo(),numero,"ESTORNO",item.getQuantidade()));
            }
            default -> throw new IllegalStateException("Transição de status inválida.");
        }
        historicos.save(new com.payloadexpress_ecommerce.modelo.HistoricoPedido(p));
        return resposta(p);
    }

    private static ProcessadorPagamento simulador(com.payloadexpress_ecommerce.modelo.Pagamento pg) {
        return new ProcessadorPagamento() {
            public boolean processar(BigDecimal valor) { return true; }
            public String getDescricao() { return pg.getMetodo(); }
            public String getComprovante() { return pg.getReferencia(); }
        };
    }

    private void adicionarItens(Pedido pedido, List<ItemPedidoRequest> itens) throws EstoqueInsuficienteException {
        for (ItemPedidoRequest item : itens) {
            Produto produto = produtos.bloquear(item.codigoProduto())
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
                new ItemPedidoResponse(i.getProduto().getCodigo(), i.getNomeProduto(),
                        i.getQuantidade(), i.getPrecoPraticado(), i.calcularSubtotal(), i.isSnapshotReconstruido())).toList();
        return new PedidoResponse(p.getNumero(), p.getCliente().getDocumento(), p.getData(),
                p.getSituacaoPedido(), p.getSituacaoPagamento(), p.getComprovante(),
                p.getTotal(), itens, p.getCliente().getNome(), p.getCliente().getEmail(), p.getEndereco(),
                p.getTipoPagamento(), p.getCriadoEm(), p.getCriadoEm() == null);
    }
}
