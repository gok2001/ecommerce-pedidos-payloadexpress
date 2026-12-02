package com.payloadexpress_ecommerce;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.payloadexpress_ecommerce.api.dto.*;
import com.payloadexpress_ecommerce.excecao.PagamentoRecusadoException;
import com.payloadexpress_ecommerce.modelo.*;
import com.payloadexpress_ecommerce.repositorio.PedidoRepository;
import com.payloadexpress_ecommerce.repositorio.ProdutoRepository;
import com.payloadexpress_ecommerce.servico.ClienteService;
import com.payloadexpress_ecommerce.servico.PedidoService;
import com.payloadexpress_ecommerce.servico.ProdutoService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestSecurityConfig.class)
@ExtendWith(MockitoExtension.class)
@Transactional
class PedidoFluxoIT {
    private final ClienteService clientes;
    private final ProdutoService produtos;
    private final PedidoService pedidos;
    private final ProdutoRepository produtoRepository;
    private final PedidoRepository pedidoRepository;
    private final EntityManager entityManager;
    private final MockMvc mvc;

    @Mock private ProcessadorPagamento gateway;

    @Autowired
    PedidoFluxoIT(ClienteService clientes, ProdutoService produtos, PedidoService pedidos,
            ProdutoRepository produtoRepository, PedidoRepository pedidoRepository, EntityManager entityManager,
            MockMvc mvc) {
        this.clientes = clientes;
        this.produtos = produtos;
        this.pedidos = pedidos;
        this.produtoRepository = produtoRepository;
        this.pedidoRepository = pedidoRepository;
        this.entityManager = entityManager;
        this.mvc = mvc;
    }

    @Test
    void fluxoCompletoRegistraPedidoPagaEAtualizaEstoque() throws Exception {
        clientes.criar(new ClienteRequest("Ana Silva", "12345678901", "ana@example.com", "16999999999", "Rua A, 10"));
        produtos.criar(new ProdutoRequest("TEC-IT-1", "Teclado", "Mecânico", new BigDecimal("120.00"), 5));
        PedidoResponse criado = pedidos.criar(new PedidoRequest("PED-IT-1", "12345678901", LocalDate.now().toString(),
                List.of(new ItemPedidoRequest("TEC-IT-1", 2))));

        when(gateway.processar(eq(new BigDecimal("240.00")))).thenReturn(true);
        when(gateway.getDescricao()).thenReturn("Gateway de cartão");
        when(gateway.getComprovante()).thenReturn("PG-123");

        PedidoResponse pago = pedidos.pagar(criado.numero(), gateway);
        entityManager.flush();
        entityManager.clear();

        Pedido persistido = pedidoRepository.findById(criado.numero()).orElseThrow();
        Produto produtoPersistido = produtoRepository.findById("TEC-IT-1").orElseThrow();
        assertAll("pedido pago",
                () -> assertEquals(SituacaoPagamento.PAGO, pago.pagamento()),
                () -> assertEquals(SituacaoPedido.PROCESSANDO, pago.situacao()),
                () -> assertEquals("PG-123", pago.comprovante()),
                () -> assertEquals(new BigDecimal("240.00"), pago.valorTotal()),
                () -> assertEquals(3, produtoPersistido.getQuantidadeEmEstoque()),
                () -> assertEquals(SituacaoPagamento.PAGO, persistido.getSituacaoPagamento()));
        verify(gateway, times(1)).processar(new BigDecimal("240.00"));
        verify(gateway, times(1)).getComprovante();
    }

    @Test
    void pagamentoRecusadoPreservaSituacaoEstoqueEComprovante() throws Exception {
        clientes.criar(new ClienteRequest("Bruno Lima", "12345678902", "bruno@example.com", "16988888888", "Rua B, 20"));
        produtos.criar(new ProdutoRequest("TEC-IT-2", "Mouse", "Óptico", new BigDecimal("80.00"), 4));
        PedidoResponse criado = pedidos.criar(new PedidoRequest("PED-IT-2", "12345678902", LocalDate.now().toString(),
                List.of(new ItemPedidoRequest("TEC-IT-2", 1))));

        when(gateway.processar(eq(new BigDecimal("80.00")))).thenReturn(false);
        when(gateway.getDescricao()).thenReturn("Gateway de cartão");

        assertThrows(PagamentoRecusadoException.class, () -> pedidos.pagar(criado.numero(), gateway));
        entityManager.flush();
        entityManager.clear();
        Pedido persistido = pedidoRepository.findById(criado.numero()).orElseThrow();
        Produto produtoPersistido = produtoRepository.findById("TEC-IT-2").orElseThrow();

        assertAll("pagamento recusado sem efeitos colaterais",
                () -> assertEquals(SituacaoPagamento.ABERTO, persistido.getSituacaoPagamento()),
                () -> assertEquals(SituacaoPedido.PENDENTE, persistido.getSituacaoPedido()),
                () -> assertNull(persistido.getComprovante()),
                () -> assertEquals(3, produtoPersistido.getQuantidadeEmEstoque()));
        verify(gateway, times(1)).processar(new BigDecimal("80.00"));
        verify(gateway, never()).getComprovante();
    }

    @Test
    void cadastroELoginGeramTokenJwt() throws Exception {
        String json = "{\"nome\":\"Usuária de Teste\",\"documento\":\"98765432100\","
                + "\"email\":\"login.teste@example.com\",\"telefone\":\"16977776666\","
                + "\"endereco\":\"Rua do Teste, 100\",\"senha\":\"senhaSegura123\"}";
        mvc.perform(post("/api/v1/auth/register").contentType("application/json").content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.role").value("CLIENTE"));
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                .content("{\"email\":\"login.teste@example.com\",\"senha\":\"senhaSegura123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.email").value("login.teste@example.com"));
    }

    @Test
    void apiExponeCrudValidacaoEFluxoREST() throws Exception {
        String cpf = "12345678903";
        String produto = "TEC-HTTP-1";
        String pedido = "PED-HTTP-1";
        String data = LocalDate.now().toString();

        mvc.perform(post("/api/v1/clientes").contentType("application/json")
                .content("{\"nome\":\"Carla Souza\",\"documento\":\"" + cpf
                        + "\",\"email\":\"carla@example.com\",\"telefone\":\"16977777777\",\"endereco\":\"Rua C, 30\"}"))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"));
        mvc.perform(get("/api/v1/clientes?page=0&size=10")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/clientes/" + cpf)).andExpect(status().isOk()).andExpect(jsonPath("$.documento").value(cpf));
        mvc.perform(put("/api/v1/clientes/" + cpf).contentType("application/json")
                .content("{\"nome\":\"Carla Souza\",\"documento\":\"" + cpf
                        + "\",\"email\":\"carla@example.com\",\"telefone\":\"16977777777\",\"endereco\":\"Rua C, 31\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/produtos").contentType("application/json")
                .content("{\"codigo\":\"" + produto + "\",\"nome\":\"Headset\",\"descricao\":\"USB\",\"preco\":80.00,\"quantidadeEmEstoque\":5}"))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"));
        mvc.perform(get("/api/v1/produtos?page=0&size=10")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/produtos/" + produto)).andExpect(status().isOk());
        mvc.perform(put("/api/v1/produtos/" + produto).contentType("application/json")
                .content("{\"codigo\":\"" + produto + "\",\"nome\":\"Headset USB\",\"descricao\":\"USB\",\"preco\":80.00,\"quantidadeEmEstoque\":5}"))
                .andExpect(status().isOk());

        String pedidoJson = "{\"numero\":\"" + pedido + "\",\"documentoCliente\":\"" + cpf
                + "\",\"data\":\"" + data + "\",\"enderecoEntrega\":\"Rua C, 55\",\"itens\":[{\"codigoProduto\":\"" + produto + "\",\"quantidade\":2}]}";
        mvc.perform(post("/api/v1/pedidos").contentType("application/json").content(pedidoJson))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.enderecoEntrega").value("Rua C, 55"));
        mvc.perform(get("/api/v1/pedidos?page=0&size=10")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/pedidos/" + pedido)).andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].quantidade").value(2));
        mvc.perform(put("/api/v1/pedidos/" + pedido).contentType("application/json").content(pedidoJson))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/pedidos/" + pedido + "/pagamento").contentType("application/json")
                .content("{\"tipo\":\"PIX\",\"aprovado\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pagamento").value("PAGO"));
        mvc.perform(get("/api/v1/pagamentos?page=0&size=10"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].pedidoNumero").value(pedido));
        mvc.perform(delete("/api/v1/pedidos/" + pedido)).andExpect(status().isConflict());

        mvc.perform(post("/api/v1/produtos").contentType("application/json")
                .content("{\"codigo\":\"BAD\",\"nome\":\"\",\"descricao\":\"x\",\"preco\":1,\"quantidadeEmEstoque\":1}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/api/v1/produtos/INEXISTENTE")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Not Found"));
        mvc.perform(delete("/api/v1/clientes/" + cpf)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/produtos/" + produto)).andExpect(status().isNoContent());
    }
}
