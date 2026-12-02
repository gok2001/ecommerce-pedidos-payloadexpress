package com.payloadexpress_ecommerce.servico;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.payloadexpress_ecommerce.api.dto.ClienteRequest;
import com.payloadexpress_ecommerce.api.dto.ClienteResponse;
import com.payloadexpress_ecommerce.modelo.Cliente;
import com.payloadexpress_ecommerce.repositorio.ClienteRepository;
import com.payloadexpress_ecommerce.repositorio.UsuarioRepository;

@Service
public class ClienteService {
    private final ClienteRepository clientes;
    private final UsuarioRepository usuarios;
    public ClienteService(ClienteRepository clientes, UsuarioRepository usuarios) {
        this.clientes = clientes;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public Page<ClienteResponse> listar(Pageable pageable) {
        return clientes.findByAtivoTrue(pageable).map(ClienteService::resposta);
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(String documento) { return resposta(obter(documento)); }

    @Transactional(readOnly = true)
    public ClienteResponse buscarPorEmail(String email) {
        Cliente cliente = clientes.findByEmailIgnoreCaseAndAtivoTrue(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado."));
        return resposta(cliente);
    }

    @Transactional
    public ClienteResponse atualizarPorEmail(String email, ClienteRequest req) {
        Cliente cliente = clientes.findByEmailIgnoreCaseAndAtivoTrue(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado."));
        if (!cliente.getDocumento().equals(req.documento().replaceAll("\\D", ""))) {
            throw new IllegalArgumentException("Não é permitido alterar o CPF do cadastro.");
        }
        if (!cliente.getEmail().equalsIgnoreCase(req.email())) {
            throw new IllegalArgumentException("A alteração do e-mail de acesso deve ser feita em um fluxo próprio.");
        }
        cliente.setNome(req.nome());
        cliente.setTelefone(req.telefone());
        cliente.setEndereco(req.endereco());
        return resposta(clientes.save(cliente));
    }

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
        String emailAnterior = cliente.getEmail();
        cliente.setNome(req.nome());
        cliente.setEmail(req.email());
        usuarios.findByEmailIgnoreCaseAndAtivoTrue(emailAnterior).ifPresent(usuario -> usuario.atualizarEmail(req.email()));
        cliente.setTelefone(req.telefone());
        cliente.setEndereco(req.endereco());
        return resposta(clientes.save(cliente));
    }

    @Transactional
    public void excluir(String documento) {
        Cliente cliente = obter(documento);
        cliente.desativar();
        usuarios.findByEmailIgnoreCaseAndAtivoTrue(cliente.getEmail()).ifPresent(usuario -> usuario.desativar());
    }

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
