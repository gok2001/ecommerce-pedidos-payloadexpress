package com.payloadexpress_ecommerce.servico;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.payloadexpress_ecommerce.api.dto.ProdutoRequest;
import com.payloadexpress_ecommerce.api.dto.ProdutoResponse;
import com.payloadexpress_ecommerce.modelo.Produto;
import com.payloadexpress_ecommerce.repositorio.ProdutoRepository;

@Service
public class ProdutoService {
    private final ProdutoRepository produtos;
    public ProdutoService(ProdutoRepository produtos) { this.produtos = produtos; }

    @Transactional(readOnly = true)
    public Page<ProdutoResponse> listar(Pageable pageable) {
        return produtos.findByAtivoTrue(pageable).map(ProdutoService::resposta);
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscar(String codigo) { return resposta(obter(codigo)); }

    @Transactional
    public ProdutoResponse criar(ProdutoRequest req) {
        if (produtos.existsById(req.codigo())) throw new RecursoDuplicadoException("Já existe produto com esse código.");
        Produto produto = new Produto(req.codigo(), req.nome(), req.descricao(), req.preco(), req.quantidadeEmEstoque(), req.categoria(), req.imagemUrl());
        return resposta(produtos.save(produto));
    }

    @Transactional
    public ProdutoResponse atualizar(String codigo, ProdutoRequest req) {
        Produto produto = obter(codigo);
        if (!codigo.equals(req.codigo())) throw new IllegalArgumentException("O código da URL deve corresponder ao código do corpo.");
        produto.setNome(req.nome());
        produto.setDescricao(req.descricao());
        produto.setPreco(req.preco());
        produto.setQuantidadeEmEstoque(req.quantidadeEmEstoque());
        produto.setCategoria(req.categoria());
        produto.setImagemUrl(req.imagemUrl());
        return resposta(produtos.save(produto));
    }

    @Transactional
    public void excluir(String codigo) { obter(codigo).desativar(); }

    private Produto obter(String codigo) {
        return produtos.findByCodigoAndAtivoTrue(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + codigo));
    }

    private static ProdutoResponse resposta(Produto p) {
        return new ProdutoResponse(p.getCodigo(), p.getNome(), p.getDescricao(), p.getPreco(),
                p.getQuantidadeEmEstoque(), p.isAtivo(), p.getCategoria(), p.getImagemUrl());
    }
}
