package com.payloadexpress_ecommerce;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import com.fasterxml.jackson.databind.*;
import com.payloadexpress_ecommerce.api.dto.*;
import com.payloadexpress_ecommerce.modelo.*;
import com.payloadexpress_ecommerce.repositorio.*;
import com.payloadexpress_ecommerce.servico.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class IntegracaoLojaIT {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ProdutoService produtos;
    @Autowired ProdutoRepository produtoRepo;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;
    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean PagamentoRepository pagamentoRepo;
    private String admin;
    private String adminEmail;
    private String codigo;
    private static final AtomicInteger sequencia=new AtomicInteger();
    private record Conta(MockHttpSession session,String email,String cpf) {}
    private record Resultado(JsonNode pedido, MockHttpSession session) {}
    @BeforeEach void preparar() {
        String unique=UUID.randomUUID().toString(); admin="admin-"+unique+"@teste.com"; adminEmail=admin; codigo="P-"+unique.substring(0,8);
        admin=usuarios.save(new Usuario("Admin",adminEmail,encoder.encode("Senha1234"),"ADMIN",null)).getId();
        produtos.criar(new ProdutoRequest(codigo,"Original","Produto de teste",new BigDecimal("25.50"),10,"Acessórios","https://example.com/p.png",true));
    }
    private static String cpf() {
        String base=String.format("%09d",700000000+sequencia.incrementAndGet());
        for(int n=9;n<=10;n++) { int soma=0; for(int i=0;i<n;i++) soma+=(base.charAt(i)-'0')*(n+1-i); int d=11-soma%11; base+=d>=10?0:d; }
        return base;
    }
    private Conta conta() throws Exception {
        String cpf=cpf(), email="cliente-"+UUID.randomUUID()+"@teste.com";
        var result=mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("nome","Ana","email",email,"cpf",cpf,"telefone","16999999999","senha","Senha1234"))))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("CLIENTE")).andExpect(jsonPath("$.senhaHash").doesNotExist()).andReturn();
        return new Conta((MockHttpSession)result.getRequest().getSession(false),email,cpf);
    }
    private String corpo(String metodo,int quantidade) throws Exception {
        return json.writeValueAsString(Map.of("endereco","Rua A, 10","formaPagamento",metodo,"itens",List.of(Map.of("produtoId",codigo,"quantidade",quantidade))));
    }
    private JsonNode checkout(Conta c,String metodo,int quantidade,String key) throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",key)
            .contentType("application/json").content(corpo(metodo,quantidade))).andExpect(status().isCreated())
            .andExpect(header().exists("Location")).andReturn().getResponse().getContentAsString());
    }
    private ResultActions alterarStatus(String numero,String destino) throws Exception {
        return mvc.perform(patch("/api/v1/pedidos/"+numero).with(user(admin).roles("ADMIN")).with(csrf())
            .contentType("application/json").content("{\"status\":\""+destino+"\"}"));
    }
    @Test void sessaoCadastroLoginLogoutExpiracaoECsrf() throws Exception {
        Conta c=conta();
        assertTrue(encoder.matches("Senha1234",usuarios.findByEmail(c.email).orElseThrow().getSenhaHash()));
        mvc.perform(get("/api/v1/auth/me").session(c.session)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(c.email));
        mvc.perform(post("/api/v1/auth/logout").session(c.session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/logout").session(c.session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").with(csrf()).contentType("application/json").content(json.writeValueAsString(Map.of("email",c.email,"senha","errada"))))
            .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").isString());
        var login=mvc.perform(post("/api/v1/auth/login").with(csrf()).contentType("application/json").content(json.writeValueAsString(Map.of("email",c.email,"senha","Senha1234"))))
            .andExpect(status().isOk()).andReturn();
        var session=(MockHttpSession)login.getRequest().getSession(false);
        mvc.perform(get("/api/v1/auth/csrf").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.token").isString());
        session.invalidate();
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }
    @Test void csrfRealRodaEntreCadastroELogout() throws Exception {
        var csrfResponse=mvc.perform(get("/api/v1/auth/csrf")).andExpect(status().isOk()).andReturn();
        var session=(MockHttpSession)csrfResponse.getRequest().getSession(false);
        String token=json.readTree(csrfResponse.getResponse().getContentAsString()).get("token").asText();
        String email="real-"+UUID.randomUUID()+"@teste.com";
        mvc.perform(post("/api/v1/auth/register").session(session).header("X-CSRF-TOKEN",token).contentType("application/json")
            .content(json.writeValueAsString(Map.of("nome","Ana","email",email,"cpf",cpf(),"telefone","16999999999","senha","Senha1234"))))
            .andExpect(status().isCreated());
        var updated=mvc.perform(get("/api/v1/auth/csrf").session(session)).andReturn();
        String novo=json.readTree(updated.getResponse().getContentAsString()).get("token").asText();
        assertNotEquals(token,novo);
        mvc.perform(post("/api/v1/auth/logout").session(session).header("X-CSRF-TOKEN",novo)).andExpect(status().isNoContent());
    }
    @Test void permissoesIsolamClientesEPedidos() throws Exception {
        Conta a=conta(),b=conta(); JsonNode order=checkout(a,"PIX",1,UUID.randomUUID().toString());
        mvc.perform(get("/api/v1/pedidos/"+order.get("id").asText()).session(b.session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/clientes/"+a.cpf).session(b.session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/clientes/"+a.cpf).session(a.session)).andExpect(status().isOk());
        for(String path:List.of("/api/v1/clientes","/api/v1/pedidos","/api/v1/pagamentos")) {
            mvc.perform(get(path).session(a.session)).andExpect(status().isForbidden());
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/v1/produtos").session(a.session).with(csrf()).contentType("application/json").content("{}" )).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/pedidos/meus").session(b.session)).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/v1/pedidos/meus").session(a.session)).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/v1/pedidos/"+order.get("id").asText()).session(a.session)).andExpect(status().isOk());
    }
    @Test void checkoutPreservaSnapshotsIgnoraValoresEAvancaEstados() throws Exception {
        Conta c=conta(); String key=UUID.randomUUID().toString();
        String adulterado=corpo("CARTAO",2).replaceFirst("\\{","{\"clienteEmail\":\"outro@teste.com\",\"total\":0.01,\"precoUnitario\":0.01,");
        var result=mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",key).contentType("application/json").content(adulterado))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(51.00)).andExpect(jsonPath("$.status").value("PROCESSANDO"))
            .andExpect(jsonPath("$.clienteEmail").value(c.email)).andExpect(jsonPath("$.endereco").value("Rua A, 10"))
            .andExpect(jsonPath("$.dataCriacao").isString()).andReturn();
        String id=json.readTree(result.getResponse().getContentAsString()).get("id").asText();
        assertEquals(8,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        produtos.atualizar(codigo,new ProdutoRequest(codigo,"Renomeado","Alterado",new BigDecimal("99.00"),8,"Acessórios",null,true));
        mvc.perform(get("/api/v1/pedidos/"+id).session(c.session)).andExpect(jsonPath("$.itens[0].nome").value("Original")).andExpect(jsonPath("$.itens[0].precoUnitario").value(25.50));
        alterarStatus(id,"ENTREGUE").andExpect(status().isConflict());
        alterarStatus(id,"ENVIADO").andExpect(status().isOk()); alterarStatus(id,"ENTREGUE").andExpect(status().isOk());
        alterarStatus(id,"CANCELADO").andExpect(status().isConflict());
        mvc.perform(get("/api/v1/pagamentos").with(user(admin).roles("ADMIN"))).andExpect(status().isOk());
    }
    @Test void boletoPodeSerConfirmadoOuCanceladoSemDuplicarReposicao() throws Exception {
        Conta c=conta(); String id=checkout(c,"BOLETO",2,UUID.randomUUID().toString()).get("id").asText();
        alterarStatus(id,"CANCELADO").andExpect(status().isOk()); alterarStatus(id,"CANCELADO").andExpect(status().isOk());
        assertEquals(10,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        assertEquals("CANCELADO",jdbc.queryForObject("select status from pagamentos where pedido_numero=?",String.class,id));
        String outro=checkout(c,"BOLETO",1,UUID.randomUUID().toString()).get("id").asText();
        alterarStatus(outro,"PROCESSANDO").andExpect(status().isOk()).andExpect(jsonPath("$.pagamento").value("PAGO"));
        alterarStatus(outro,"PENDENTE").andExpect(status().isConflict());
    }
    @Test void idempotenciaERollbackNaoCriamEfeitosParciais() throws Exception {
        Conta c=conta(); String key=UUID.randomUUID().toString();
        String id=checkout(c,"PIX",2,key).get("id").asText(); assertEquals(id,checkout(c,"PIX",2,key).get("id").asText());
        assertEquals(8,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",key).contentType("application/json").content(corpo("PIX",3))).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).contentType("application/json").content(corpo("PIX",1))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",UUID.randomUUID().toString()).contentType("application/json").content(corpo("PIX",99))).andExpect(status().isConflict());
        assertEquals(8,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        assertEquals(1,jdbc.queryForObject("select count(*) from pedidos where cliente_documento=?",Integer.class,c.cpf));
        assertEquals(1,jdbc.queryForObject("select count(*) from pagamentos where pedido_numero=?",Integer.class,id));
    }
    @Test void concorrenciaNaoVendeUltimaUnidadeDuasVezes() throws Exception {
        produtos.atualizar(codigo,new ProdutoRequest(codigo,"Original","Teste",new BigDecimal("25.50"),1));
        Conta a=conta(),b=conta(); var start=new CountDownLatch(1); var pool=Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results=new ArrayList<>();
            for(Conta c:List.of(a,b)) results.add(pool.submit(() -> { start.await(); return mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",UUID.randomUUID().toString()).contentType("application/json").content(corpo("PIX",1))).andReturn().getResponse().getStatus(); }));
            start.countDown(); List<Integer> statuses=new ArrayList<>(); for(var r:results) statuses.add(r.get(20,TimeUnit.SECONDS));
            Collections.sort(statuses); assertEquals(List.of(201,409),statuses);
            assertEquals(0,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        } finally { pool.shutdownNow(); }
    }
    @Test void repeticoesConcorrentesRetornamMesmoPedido() throws Exception {
        Conta c=conta(); String key=UUID.randomUUID().toString(); var pool=Executors.newFixedThreadPool(2); var start=new CountDownLatch(1);
        try {
            Callable<String> call=() -> { start.await(); return checkout(c,"PIX",1,key).get("id").asText(); };
            var a=pool.submit(call);var b=pool.submit(call);start.countDown();assertEquals(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));
            assertEquals(9,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        } finally {pool.shutdownNow();}
    }
    @Test void validacoesDuplicidadeCatalogoECors() throws Exception {
        Conta c=conta();
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json").content(json.writeValueAsString(Map.of("nome","Ana","email",c.email,"cpf",c.cpf,"telefone","16999999999","senha","Senha1234")))).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json").content(json.writeValueAsString(Map.of("nome","Ana","email","invalid@teste.com","cpf","11111111111","telefone","16999999999","senha","Senha1234")))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/categorias")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/produtos?nome=Original&categoria=Acessórios")).andExpect(status().isOk());
        produtos.excluir(codigo);
        mvc.perform(get("/api/v1/produtos/"+codigo)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/produtos/"+codigo).with(user(admin).roles("ADMIN"))).andExpect(status().isOk());
        produtos.atualizar(codigo,new ProdutoRequest(codigo,"Voltou","Teste",new BigDecimal("25.50"),10));
        mvc.perform(get("/api/v1/produtos/"+codigo)).andExpect(status().isOk());
        mvc.perform(options("/api/v1/pedidos").header("Origin","http://localhost:5173").header("Access-Control-Request-Method","POST").header("Access-Control-Request-Headers","X-CSRF-TOKEN,Idempotency-Key")).andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Credentials","true"));
        mvc.perform(options("/api/v1/pedidos").header("Origin","https://intruso.test").header("Access-Control-Request-Method","POST")).andExpect(status().isForbidden());
    }
    @Test void inativacaoBloqueiaSessaoExistente() throws Exception {
        Conta c=conta(); jdbc.update("update clientes set ativo=false where documento=?",c.cpf);
        mvc.perform(get("/api/v1/auth/me").session(c.session)).andExpect(status().isUnauthorized());
    }
    @Test void falhaNoPagamentoDesfazPedidoItensEEstoque() throws Exception {
        Conta c=conta();
        org.mockito.Mockito.doThrow(new IllegalStateException("Falha simulada de persistência do pagamento."))
            .when(pagamentoRepo).save(org.mockito.ArgumentMatchers.any(Pagamento.class));
        mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",UUID.randomUUID().toString())
            .contentType("application/json").content(corpo("PIX",2))).andExpect(status().isConflict());
        assertEquals(10,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        assertEquals(0,jdbc.queryForObject("select count(*) from pedidos where cliente_documento=?",Integer.class,c.cpf));
        assertEquals(0,jdbc.queryForObject("select count(*) from itens_pedido where produto_codigo=?",Integer.class,codigo));
        assertEquals(0,jdbc.queryForObject("select count(*) from checkout_idempotencia where usuario_id=?",Integer.class,usuarios.findByEmail(c.email).orElseThrow().getId()));
    }

    @Test void errosDeEntradaESessaoExpiradaEmEscritaSaoPadronizados() throws Exception {
        mvc.perform(post("/api/v1/pedidos").contentType("application/json").content("{}"))
            .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").isString());
        mvc.perform(post("/api/v1/auth/register").contentType("application/json").content("{}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json").content("x".repeat(65537)))
            .andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.status").value(413));
        mvc.perform(get("/api/v1/produtos?ativo=banana")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/produtos?sort=campoInexistente")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/nao-existe").with(user(admin).roles("ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/produtos").with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("codigo","BAD-"+codigo,"nome","Ruim","descricao","Teste","preco",1,"quantidadeEmEstoque",1,"imagem","http:///"))))
            .andExpect(status().isBadRequest());
    }

    @Test void sessaoNaoPodeMudarDeDonoQuandoEmailForReutilizado() throws Exception {
        Conta a=conta();
        String idOriginal=usuarios.findByEmail(a.email).orElseThrow().getId();
        String novoEmail="novo-"+UUID.randomUUID()+"@teste.com";
        mvc.perform(put("/api/v1/clientes/"+a.cpf).session(a.session).with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("nome","Ana","cpf",a.cpf,"email",novoEmail,"telefone","16999999999"))))
            .andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("nome","Outra pessoa","cpf",cpf(),"email",a.email,"telefone","16999999999","senha","OutraSenha123"))))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/auth/me").session(a.session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(idOriginal)).andExpect(jsonPath("$.email").value(novoEmail));
        mvc.perform(get("/api/v1/pedidos/meus").session(a.session)).andExpect(status().isOk());
    }
    @Test void permissaoDaSessaoAcompanhaPerfilAtualNoBanco() throws Exception {
        var login=mvc.perform(post("/api/v1/auth/login").with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("email",adminEmail,"senha","Senha1234")))).andExpect(status().isOk()).andReturn();
        var session=(MockHttpSession)login.getRequest().getSession(false);
        jdbc.update("update usuarios set perfil='CLIENTE' where email=?",adminEmail);
        mvc.perform(get("/api/v1/clientes").session(session)).andExpect(status().isForbidden());
    }
    @Test void edicaoComEstoqueDesatualizadoNaoApagaVendaConcorrente() throws Exception {
        Conta c=conta();
        checkout(c,"PIX",2,UUID.randomUUID().toString());
        mvc.perform(put("/api/v1/produtos/"+codigo).with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("codigo",codigo,"nome","Novo nome","descricao","Teste","preco",30,"quantidadeEmEstoque",10,"versao",0))))
            .andExpect(status().isConflict());
        assertEquals(8,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
    }
    @Test void quantidadeFracionariaEMidiaIncorretaSaoRejeitadas() throws Exception {
        Conta c=conta();
        mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",UUID.randomUUID().toString())
            .contentType("application/json").content(corpo("PIX",1).replace("\"quantidade\":1","\"quantidade\":1.5")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/auth/login").with(csrf()).contentType("text/plain").content("{}"))
            .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.message").isString());
    }

    @Test void normalizacaoDuplicidadeEValidacaoDeCadastro() throws Exception {
        String cpf=cpf(), email="normal-"+UUID.randomUUID()+"@teste.com";
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("nome"," Ana ","cpf",cpf,"email","  "+email.toUpperCase(java.util.Locale.ROOT)+"  ","telefone","(16) 99999-9999","senha","Senha1234"))))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.nome").value("Ana")).andExpect(jsonPath("$.email").value(email));
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("nome","Outro","cpf",cpf(),"email",email,"telefone","16999999999","senha","Senha1234"))))
            .andExpect(status().isConflict());
        for(String senha:List.of("curta", "á".repeat(40))) {
            mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
                .content(json.writeValueAsString(Map.of("nome","Ana","cpf",cpf(),"email","senha-"+UUID.randomUUID()+"@teste.com","telefone","16999999999","senha",senha))))
                .andExpect(status().isBadRequest());
        }
    }
    @Test void clienteNaoPodeAlterarOutroClienteOuAdministrarPedidos() throws Exception {
        Conta a=conta(),b=conta(); String pedido=checkout(a,"BOLETO",1,UUID.randomUUID().toString()).get("id").asText();
        mvc.perform(put("/api/v1/clientes/"+a.cpf).session(b.session).with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("nome","Invasor","cpf",a.cpf,"email",a.email,"telefone","16999999999"))))
            .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/pedidos/"+pedido).session(b.session).with(csrf()).contentType("application/json").content("{\"status\":\"PROCESSANDO\"}"))
            .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/produtos/"+codigo).session(a.session).with(csrf())).andExpect(status().isForbidden());
        assertEquals("Ana",jdbc.queryForObject("select nome from clientes where documento=?",String.class,a.cpf));
    }
    @Test void itensRepetidosSaoConsolidadosETotaisPersistidos() throws Exception {
        Conta c=conta();
        String body=json.writeValueAsString(Map.of("endereco","Rua A","formaPagamento","PIX","itens",List.of(
            Map.of("produtoId",codigo,"quantidade",1),Map.of("produtoId",codigo,"quantidade",2))));
        var result=mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",UUID.randomUUID().toString())
            .contentType("application/json").content(body)).andExpect(status().isCreated())
            .andExpect(jsonPath("$.itens.length()").value(1)).andExpect(jsonPath("$.itens[0].quantidade").value(3))
            .andExpect(jsonPath("$.total").value(76.50)).andReturn();
        String id=json.readTree(result.getResponse().getContentAsString()).get("id").asText();
        assertEquals(0,new BigDecimal("76.50").compareTo(jdbc.queryForObject("select total from pedidos where numero=?",BigDecimal.class,id)));
        assertEquals(0,new BigDecimal("76.50").compareTo(jdbc.queryForObject("select subtotal from pedidos where numero=?",BigDecimal.class,id)));
        assertEquals(7,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
    }
    @Test void produtoAusenteEmUltimoItemNaoGeraPedidoParcial() throws Exception {
        Conta c=conta();
        String body=json.writeValueAsString(Map.of("endereco","Rua A","formaPagamento","PIX","itens",List.of(
            Map.of("produtoId",codigo,"quantidade",1),Map.of("produtoId","ZZZ-INEXISTENTE","quantidade",1))));
        mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",UUID.randomUUID().toString())
            .contentType("application/json").content(body)).andExpect(status().isNotFound());
        assertEquals(10,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        assertEquals(0,jdbc.queryForObject("select count(*) from pedidos where cliente_documento=?",Integer.class,c.cpf));
    }
    @Test void cancelamentosConcorrentesGeramSomenteUmEstorno() throws Exception {
        Conta c=conta(); String id=checkout(c,"BOLETO",2,UUID.randomUUID().toString()).get("id").asText();
        var pool=Executors.newFixedThreadPool(2); var start=new CountDownLatch(1);
        try {
            Callable<Integer> call=() -> { start.await();return alterarStatus(id,"CANCELADO").andReturn().getResponse().getStatus(); };
            var a=pool.submit(call);var b=pool.submit(call);start.countDown();assertEquals(200,a.get(20,TimeUnit.SECONDS));assertEquals(200,b.get(20,TimeUnit.SECONDS));
        } finally { pool.shutdownNow(); }
        assertEquals(10,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        assertEquals(1,jdbc.queryForObject("select count(*) from movimentacoes_estoque where pedido_numero=? and tipo='ESTORNO'",Integer.class,id));
        assertEquals(1,jdbc.queryForObject("select count(*) from historico_pedido where pedido_numero=? and status='CANCELADO'",Integer.class,id));
    }
    @Test void errosInesperadosNaoExibemDetalhesERevertemCheckout() throws Exception {
        Conta c=conta();
        org.mockito.Mockito.doThrow(new RuntimeException("senha=segredo-interno"))
            .when(pagamentoRepo).save(org.mockito.ArgumentMatchers.any(Pagamento.class));
        var result=mvc.perform(post("/api/v1/pedidos").session(c.session).with(csrf()).header("Idempotency-Key",UUID.randomUUID().toString())
            .contentType("application/json").content(corpo("PIX",1))).andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.message").value("Falha interna ao processar a solicitação.")).andReturn();
        assertFalse(result.getResponse().getContentAsString().contains("segredo-interno"));
        assertEquals(10,produtoRepo.findById(codigo).orElseThrow().getQuantidadeEmEstoque());
        assertEquals(0,jdbc.queryForObject("select count(*) from pedidos where cliente_documento=?",Integer.class,c.cpf));
    }
    @Test void versaoAtualPermiteEditarEInativacaoPreservaHistorico() throws Exception {
        Conta c=conta();String id=checkout(c,"PIX",1,UUID.randomUUID().toString()).get("id").asText();
        Long versao=produtoRepo.findById(codigo).orElseThrow().getVersao();
        var updated=mvc.perform(put("/api/v1/produtos/"+codigo).with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json")
            .content(json.writeValueAsString(Map.of("codigo",codigo,"nome","Editado","descricao","Teste","preco",30,"quantidadeEmEstoque",9,"versao",versao))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.versao").value(versao+1)).andReturn();
        assertTrue(json.readTree(updated.getResponse().getContentAsString()).get("versao").asLong()>versao);
        mvc.perform(delete("/api/v1/produtos/"+codigo).with(user(admin).roles("ADMIN")).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/produtos/"+codigo)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/pedidos/"+id).session(c.session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.itens[0].nome").value("Original")).andExpect(jsonPath("$.total").value(25.50));
    }

    @Test void limiteTambemValeParaJsonComSufixoESemContentLength() throws Exception {
        mvc.perform(context -> {
            var req=new org.springframework.mock.web.MockHttpServletRequest(context,"POST","/api/v1/auth/register") {
                @Override public int getContentLength() { return -1; }
                @Override public long getContentLengthLong() { return -1; }
            };
            req.setContentType("application/vnd.payload+json");req.setContent(new byte[65537]);
            return req;
        }).andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.status").value(413));
    }

    @Test void validacoesDeProdutoBloqueiamNegativosDuplicidadeECodigosInacessiveis() throws Exception {
        var base=new java.util.HashMap<String,Object>(Map.of("codigo","NOVO-"+codigo,"nome","Produto","descricao","Teste","preco",10,"quantidadeEmEstoque",1));
        for(var campo:List.of("preco","quantidadeEmEstoque","codigo","imagem")) {
            var invalido=new java.util.HashMap<>(base);
            invalido.put(campo, switch(campo) { case "preco", "quantidadeEmEstoque" -> -1; case "codigo" -> "A/B"; default -> "javascript:alert(1)"; });
            mvc.perform(post("/api/v1/produtos").with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json").content(json.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest());
        }
        base.put("codigo",codigo);
        mvc.perform(post("/api/v1/produtos").with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json").content(json.writeValueAsString(base)))
            .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/produtos/"+codigo).with(user(admin).roles("ADMIN")).with(csrf()).contentType("application/json").content(json.writeValueAsString(base)))
            .andExpect(status().isBadRequest());
    }
    @Test void cadastroPublicoNaoAceitaEscaladaDePerfilNemTelefoneComLetras() throws Exception {
        var body=new java.util.HashMap<String,Object>(Map.of("nome","Ana","email","perfil-"+UUID.randomUUID()+"@teste.com","cpf",cpf(),"telefone","16999999999","senha","Senha1234","role","ADMIN"));
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json").content(json.writeValueAsString(body)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("CLIENTE"));
        body.put("email","fone-"+UUID.randomUUID()+"@teste.com");body.put("cpf",cpf());body.put("telefone","abc16999999999");
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json").content(json.writeValueAsString(body)))
            .andExpect(status().isBadRequest());
    }

}
