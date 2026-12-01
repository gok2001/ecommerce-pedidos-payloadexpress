package com.payloadexpress_ecommerce;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.payloadexpress_ecommerce.excecao.ClienteNaoEncontradoException;
import com.payloadexpress_ecommerce.modelo.Cliente;

class AppClienteTest {

    @Test
    void deveLancarExcecaoQuandoClienteNaoExiste() {
        Map<String, Cliente> clientes = new HashMap<>();
        String documento = "12345678901";

        ClienteNaoEncontradoException erro = assertThrows(
            ClienteNaoEncontradoException.class,
            () -> App.buscarCliente(clientes, documento)
        );

        assertEquals(documento, erro.getIdentificador());
        assertTrue(erro.getMessage().contains(documento));
        assertTrue(erro.getMessage().contains("não encontrado"));
    }

    @Test
    void deveRetornarClienteQuandoEleExiste() throws ClienteNaoEncontradoException {
        Map<String, Cliente> clientes = new HashMap<>();
        Cliente cliente = new Cliente(
            "Ana",
            "12345678901",
            "ana@email.com",
            "16999999999",
            "Rua A, 123"
        );
        clientes.put(cliente.getDocumento(), cliente);

        Cliente encontrado = App.buscarCliente(clientes, "12345678901");

        assertEquals(cliente, encontrado);
    }
}