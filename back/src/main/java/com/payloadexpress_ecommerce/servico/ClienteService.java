package com.payloadexpress_ecommerce.servico;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.payloadexpress_ecommerce.api.dto.ClienteRequest;
import com.payloadexpress_ecommerce.api.dto.ClienteResponse;
import com.payloadexpress_ecommerce.modelo.Cliente;
import com.payloadexpress_ecommerce.repositorio.ClienteRepository;

@Service
public class ClienteService {
    private final ClienteRepository clientes;
    public ClienteService(ClienteRepository clientes) { this.clientes = clientes; }

    @Transactional(readOnly = true)
    public Page<ClienteResponse> listar(Pageable pageable) {
        return clientes.findByAtivoTrue(pageable).map(ClienteService::resposta);
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(String documento) { return resposta(obter(documento)); }

    @Transactional
    public ClienteResponse criar(ClienteRequest req) {
        String documento = req.documento().replaceAll("\\D", "");
        if (clientes.existsById(documento)) throw new RecursoDuplicadoException("Já existe cliente com esse CPF.");
        Cliente cliente = novo(req);
        return resposta(clientes.save(cliente));
    }

    @Transactional
    public ClienteResponse atualizar(String documento, ClienteRequest req) {
        Cliente cliente = obter(documento);
        if (!cliente.getDocumento().equals(req.documento().replaceAll("\\D", "")))
            throw new IllegalArgumentException("O CPF da URL deve corresponder ao CPF do corpo.");
        cliente.setNome(req.nome());
        cliente.setEmail(req.email());
        cliente.setTelefone(req.telefone());
        cliente.setEndereco(req.endereco());
        return resposta(clientes.save(cliente));
    }

    @Transactional
    public void excluir(String documento) { obter(documento).desativar(); }

    private Cliente obter(String documento) {
        String cpf = documento.replaceAll("\\D", "");
        return clientes.findByDocumentoAndAtivoTrue(cpf)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado."));
    }

    private static Cliente novo(ClienteRequest r) {
        return new Cliente(r.nome(), r.documento(), r.email(), r.telefone(), r.endereco());
    }

    private static ClienteResponse resposta(Cliente c) {
        return new ClienteResponse(c.getNome(), c.getDocumento(), c.getEmail(), c.getTelefone(), c.getEndereco(), c.isAtivo());
    }
}
