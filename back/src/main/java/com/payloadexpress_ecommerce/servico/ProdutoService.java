package com.payloadexpress_ecommerce.servico;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.domain.Specification;
import com.payloadexpress_ecommerce.api.dto.*;
import com.payloadexpress_ecommerce.modelo.*;
import com.payloadexpress_ecommerce.repositorio.*;
@Service
public class ProdutoService {
    private final ProdutoRepository produtos; private final CategoriaRepository categorias;
    private final MovimentacaoEstoqueRepository movimentos;
    public ProdutoService(ProdutoRepository produtos,CategoriaRepository categorias,MovimentacaoEstoqueRepository movimentos) {
        this.produtos=produtos; this.categorias=categorias; this.movimentos=movimentos;
    }
    @Transactional(readOnly=true)
    public Page<ProdutoResponse> listar(Pageable pageable) { return listar(pageable,null,null,true); }
    @Transactional(readOnly=true)
    public Page<ProdutoResponse> listar(Pageable pageable,String nome,String categoria,Boolean ativo) {
        Specification<Produto> filtro=(root,q,cb) -> {
            var ps=new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if(ativo!=null) ps.add(cb.equal(root.get("ativo"),ativo));
            if(nome!=null && !nome.isBlank()) ps.add(cb.like(cb.lower(root.get("nome")),"%"+nome.toLowerCase(java.util.Locale.ROOT)+"%"));
            if(categoria!=null && !categoria.isBlank()) ps.add(cb.equal(root.get("categoria").get("nome"),categoria));
            return cb.and(ps.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        return produtos.findAll(filtro,pageable).map(ProdutoService::resposta);
    }
    @Transactional(readOnly=true) public ProdutoResponse buscar(String codigo) { return buscar(codigo,false); }
    @Transactional(readOnly=true) public ProdutoResponse buscar(String codigo,boolean admin) {
        Produto p=obter(codigo,false); if(!admin && !p.isAtivo()) throw new RecursoNaoEncontradoException("Produto não encontrado."); return resposta(p);
    }
    @Transactional public ProdutoResponse criar(ProdutoRequest req) {
        if(produtos.existsById(req.codigo())) throw new RecursoDuplicadoException("Já existe produto com esse código.");
        Produto p=new Produto(req.codigo(),req.nome(),req.descricao(),req.preco(),req.quantidadeEmEstoque());
        completar(p,req); produtos.saveAndFlush(p);
        if(req.quantidadeEmEstoque()>0) movimentos.save(new MovimentacaoEstoque(p.getCodigo(),null,"ENTRADA",req.quantidadeEmEstoque()));
        return resposta(p);
    }
    @Transactional public ProdutoResponse atualizar(String codigo,ProdutoRequest req) {
        Produto p=obter(codigo,true);
        if(!codigo.equals(req.codigo())) throw new IllegalArgumentException("Código é imutável.");
        if(req.versao()!=null && !req.versao().equals(p.getVersao())) throw new RecursoDuplicadoException("Produto alterado por outra operação. Recarregue antes de editar.");
        int anterior=p.getQuantidadeEmEstoque();
        p.setNome(req.nome()); p.setDescricao(req.descricao()); p.setPreco(req.preco()); p.setQuantidadeEmEstoque(req.quantidadeEmEstoque()); completar(p,req);
        int delta=req.quantidadeEmEstoque()-anterior;
        if(delta!=0) movimentos.save(new MovimentacaoEstoque(codigo,null,delta>0?"ENTRADA":"SAIDA",Math.abs(delta)));
        produtos.flush();
        return resposta(p);
    }
    @Transactional public void excluir(String codigo) { obter(codigo,true).desativar(); }
    private Produto obter(String codigo,boolean bloquear) {
        return (bloquear?produtos.bloquear(codigo):produtos.findById(codigo)).orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: "+codigo));
    }
    private void completar(Produto p,ProdutoRequest req) {
        String nome=req.categoria()==null || req.categoria().isBlank()?"Outros":req.categoria().trim();
        p.setCategoria(categorias.findByNomeIgnoreCase(nome).orElseGet(() -> categorias.saveAndFlush(new Categoria(nome))));
        if(req.imagem()!=null && !req.imagem().isBlank()) {
            java.net.URI url;
            try { url=java.net.URI.create(req.imagem()); } catch(IllegalArgumentException e) { throw new IllegalArgumentException("URL da imagem inválida."); }
            if(url.getHost()==null || !("http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme()))) throw new IllegalArgumentException("URL da imagem inválida.");
        }
        p.setImagem(req.imagem()); if(Boolean.FALSE.equals(req.ativo())) p.desativar(); else p.ativar();
    }
    private static ProdutoResponse resposta(Produto p) { return new ProdutoResponse(p.getCodigo(),p.getNome(),p.getDescricao(),p.getPreco(),p.getQuantidadeEmEstoque(),p.isAtivo(),p.getCategoria(),p.getImagem(),p.getVersao()); }
}
