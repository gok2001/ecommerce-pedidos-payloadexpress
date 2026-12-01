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

    @Autowired private com.payloadexpress_ecommerce.repositorio.UsuarioRepository usuarios;
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder encoder;

    @Test
    @org.springframework.security.test.context.support.WithMockUser(username="admin@teste.com",roles="ADMIN")
    void apiExponeCrudValidacaoEFluxoREST() throws Exception {
        var admin=usuarios.save(new Usuario("Admin", "admin@teste.com", encoder.encode("Senha1234"), "ADMIN", null));
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
            org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated(admin.getId(),null,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))));
        String cliente="{\"nome\":\"Carla\",\"cpf\":\"52998224725\",\"email\":\"carla@example.com\",\"telefone\":\"16977777777\"}";
        mvc.perform(post("/api/v1/clientes").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(cliente))
            .andExpect(status().isCreated()).andExpect(header().exists("Location"));
        mvc.perform(get("/api/v1/clientes")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/clientes/52998224725")).andExpect(status().isOk()).andExpect(jsonPath("$.cpf").value("52998224725"));
        mvc.perform(put("/api/v1/clientes/52998224725").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(cliente)).andExpect(status().isOk());
        String produto="{\"codigo\":\"TEC-HTTP-1\",\"nome\":\"Headset\",\"descricao\":\"USB\",\"preco\":80,\"quantidadeEmEstoque\":5,\"versao\":0}";
        mvc.perform(post("/api/v1/produtos").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(produto))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value("TEC-HTTP-1"));
        mvc.perform(put("/api/v1/produtos/TEC-HTTP-1").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(produto)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/produtos/INEXISTENTE")).andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("Not Found"));
        mvc.perform(post("/api/v1/produtos").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content("{}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        mvc.perform(delete("/api/v1/clientes/52998224725").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/produtos/TEC-HTTP-1").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())).andExpect(status().isNoContent());
    }
}
