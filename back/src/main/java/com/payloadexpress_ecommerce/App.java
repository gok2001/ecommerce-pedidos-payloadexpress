package com.payloadexpress_ecommerce;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.payloadexpress_ecommerce.excecao.ClienteNaoEncontradoException;
import com.payloadexpress_ecommerce.modelo.Cliente;

@SpringBootApplication
public class App {
    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }

    static Cliente buscarCliente(Map<String, Cliente> clientes, String documento) throws ClienteNaoEncontradoException {
        Cliente cliente = clientes.get(documento);
        if (cliente == null) {
            throw new ClienteNaoEncontradoException(documento);
        }
        return cliente;
    }
}
