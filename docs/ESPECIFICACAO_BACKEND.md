> Referência histórica de 27/11/2026. Para o contrato implementado e decisões aprovadas, consulte [INTEGRACAO.md](INTEGRACAO.md).

# Payload Express — Especificação técnica do Back-End

**Versão:** 1.0  
**Data:** 27/11/2026  
**Objetivo:** orientar a implementação da API REST do Payload Express e manter compatibilidade com o Front-End React atualmente desenvolvido sobre JSON Server.

## 1. Escopo

O sistema possui dois perfis: ADMIN e CLIENTE. O administrador gerencia produtos, categorias, clientes, estoque, pedidos e pagamentos. O cliente cria/consulta sua conta, navega no catálogo, mantém carrinho no Front-End, realiza checkout, simula pagamento e acompanha seus próprios pedidos.

A API definitiva deverá ser implementada com Spring Boot, Spring Web, Spring Security, Spring Data JPA, Bean Validation, MySQL e Flyway. O pagamento é acadêmico/simulado; não armazenar dados reais de cartão.

## 2. Arquitetura sugerida

```text
React + Vite
  -> camada services/adapters (sem fetch nas páginas)
  -> REST /api
  -> Controllers -> Services -> Repositories
  -> Entities/JPA -> MySQL
```

Camadas: `config`, `security`, `controller`, `service`, `repository`, `entity`, `dto/request`, `dto/response`, `mapper`, `exception` e `validation`.

## 3. Modelo relacional MySQL

### 3.1 Tabelas e campos principais

- **usuarios**: `id BIGINT PK`, `cliente_id BIGINT NULL FK`, `nome VARCHAR(120)`, `email VARCHAR(180) UNIQUE NOT NULL`, `senha_hash VARCHAR(255) NOT NULL`, `perfil ENUM('ADMIN','CLIENTE')`, `ativo BOOLEAN`, `criado_em DATETIME`, `atualizado_em DATETIME`.
- **clientes**: `id BIGINT PK`, `nome VARCHAR(120)`, `email VARCHAR(180) UNIQUE`, `cpf VARCHAR(11) UNIQUE`, `telefone VARCHAR(20)`, `ativo BOOLEAN`, `criado_em DATETIME`.
- **enderecos**: `id BIGINT PK`, `cliente_id BIGINT FK`, `apelido VARCHAR(60)`, `cep VARCHAR(8)`, `logradouro VARCHAR(150)`, `numero VARCHAR(20)`, `complemento VARCHAR(100) NULL`, `bairro VARCHAR(100)`, `cidade VARCHAR(100)`, `uf CHAR(2)`, `principal BOOLEAN`.
- **categorias**: `id BIGINT PK`, `nome VARCHAR(80) UNIQUE`, `descricao VARCHAR(255) NULL`, `ativa BOOLEAN`.
- **produtos**: `id BIGINT PK`, `categoria_id BIGINT FK NULL`, `codigo VARCHAR(40) UNIQUE`, `nome VARCHAR(160)`, `descricao TEXT`, `preco DECIMAL(12,2)`, `quantidade_estoque INT`, `imagem_url VARCHAR(500) NULL`, `ativo BOOLEAN`, `criado_em DATETIME`, `atualizado_em DATETIME`.
- **pedidos**: `id BIGINT PK`, `cliente_id BIGINT FK`, `endereco_id BIGINT FK NULL`, `status VARCHAR(25)`, `subtotal DECIMAL(12,2)`, `frete DECIMAL(12,2) DEFAULT 0`, `total DECIMAL(12,2)`, `observacao VARCHAR(500) NULL`, `criado_em DATETIME`, `atualizado_em DATETIME`.
- **itens_pedido**: `id BIGINT PK`, `pedido_id BIGINT FK`, `produto_id BIGINT FK`, `nome_produto VARCHAR(160)`, `codigo_produto VARCHAR(40)`, `quantidade INT`, `preco_unitario DECIMAL(12,2)`, `subtotal DECIMAL(12,2)`. Nome e preço são snapshots da compra.
- **pagamentos**: `id BIGINT PK`, `pedido_id BIGINT FK`, `metodo VARCHAR(20)`, `status VARCHAR(20)`, `valor DECIMAL(12,2)`, `referencia VARCHAR(100)`, `mensagem VARCHAR(255) NULL`, `criado_em DATETIME`, `atualizado_em DATETIME`.
- **historico_pedido**: `id BIGINT PK`, `pedido_id BIGINT FK`, `status_anterior VARCHAR(25) NULL`, `status_novo VARCHAR(25)`, `observacao VARCHAR(255) NULL`, `usuario_id BIGINT FK NULL`, `criado_em DATETIME`.
- **movimentacoes_estoque**: `id BIGINT PK`, `produto_id BIGINT FK`, `tipo VARCHAR(15)`, `quantidade INT`, `referencia VARCHAR(80) NULL`, `observacao VARCHAR(255) NULL`, `usuario_id BIGINT FK NULL`, `criado_em DATETIME`.

### 3.2 Relacionamentos

- `usuarios` 0..1 — 0..1 `clientes` (administrador não precisa ser cliente).
- `clientes` 1 — N `enderecos`.
- `categorias` 1 — N `produtos`.
- `clientes` 1 — N `pedidos`.
- `pedidos` 1 — N `itens_pedido`.
- `produtos` 1 — N `itens_pedido`.
- `pedidos` 1 — N `pagamentos` (permite tentativas; definir no máximo uma tentativa ativa por regra).
- `pedidos` 1 — N `historico_pedido`.
- `produtos` 1 — N `movimentacoes_estoque`.

Usar `DECIMAL`/`BigDecimal` para valores monetários. Definir índices para e-mail, CPF, código de produto, status e datas de pedido. Preferir exclusão lógica para produtos/clientes referenciados por pedidos.

## 4. Endpoints REST

Prefixo: `/api`. Respostas JSON em camelCase. Datas ISO-8601. Listagens podem retornar arrays inicialmente; paginação poderá usar `{content, page, size, totalElements, totalPages}`.

### Autenticação

| Método | Rota | Acesso | Resultado |
|---|---|---|---|
| POST | `/auth/register` | Público | Cria cliente, usuário e hash de senha |
| POST | `/auth/login` | Público | Valida e-mail/senha e retorna JWT |
| GET | `/auth/me` | Autenticado | Perfil do usuário atual |
| PATCH | `/auth/password` | Autenticado | Altera senha após validar senha atual |

Login request:
```json
{"email":"cliente@exemplo.com","senha":"SenhaForte123"}
```
Login response:
```json
{"accessToken":"<jwt>","tokenType":"Bearer","expiresIn":3600,"usuario":{"id":12,"nome":"Maria Silva","email":"cliente@exemplo.com","perfil":"CLIENTE","clienteId":8}}
```

### Produtos e categorias

| Método | Rota | Acesso |
|---|---|---|
| GET | `/produtos` | Público (somente ativos na loja); ADMIN pode consultar todos |
| GET | `/produtos/{id}` | Público se ativo; ADMIN todos |
| POST | `/produtos` | ADMIN |
| PUT | `/produtos/{id}` | ADMIN |
| DELETE | `/produtos/{id}` | ADMIN (preferir inativar se houver histórico) |
| GET | `/categorias` | Público |
| POST/PUT/DELETE | `/categorias[/{id}]` | ADMIN |

Produto request:
```json
{"codigo":"PROD007","nome":"Teclado Mecânico","descricao":"Teclado RGB","categoriaId":2,"preco":279.90,"quantidadeEmEstoque":12,"imagemUrl":"https://...","ativo":true}
```
Produto response:
```json
{"id":7,"codigo":"PROD007","nome":"Teclado Mecânico","descricao":"Teclado RGB","categoria":{"id":2,"nome":"Acessórios"},"preco":279.90,"quantidadeEmEstoque":12,"imagemUrl":"https://...","ativo":true}
```

### Clientes e endereços

| Método | Rota | Acesso |
|---|---|---|
| GET | `/clientes` | ADMIN |
| GET | `/clientes/{id}` | ADMIN ou próprio cliente |
| POST | `/clientes` | ADMIN; cadastro público deve preferir `/auth/register` |
| PUT | `/clientes/{id}` | ADMIN ou próprio cliente, campos permitidos |
| GET | `/clientes/me/enderecos` | CLIENTE |
| POST | `/clientes/me/enderecos` | CLIENTE |
| PUT/DELETE | `/enderecos/{id}` | ADMIN ou proprietário |

Cliente request:
```json
{"nome":"Maria Silva","email":"maria@exemplo.com","cpf":"12345678901","telefone":"16999990000"}
```
Endereço request:
```json
{"apelido":"Casa","cep":"13560000","logradouro":"Rua A","numero":"100","complemento":"Apto 2","bairro":"Centro","cidade":"São Carlos","uf":"SP","principal":true}
```

### Pedidos

| Método | Rota | Acesso |
|---|---|---|
| GET | `/pedidos` | ADMIN |
| GET | `/pedidos/{id}` | ADMIN ou proprietário |
| GET | `/clientes/me/pedidos` | CLIENTE |
| POST | `/pedidos` | CLIENTE autenticado |
| PATCH | `/pedidos/{id}/status` | ADMIN |
| POST | `/pedidos/{id}/cancelamento` | ADMIN ou proprietário, conforme regra |

Pedido request (o servidor identifica o cliente pelo JWT e recalcula todos os preços):
```json
{"enderecoId":21,"itens":[{"produtoId":7,"quantidade":2}],"observacao":"Entregar no período da tarde"}
```
Pedido response:
```json
{"id":104,"status":"PENDENTE","cliente":{"id":8,"nome":"Maria Silva"},"itens":[{"produtoId":7,"nomeProduto":"Teclado Mecânico","quantidade":2,"precoUnitario":279.90,"subtotal":559.80}],"subtotal":559.80,"frete":0.00,"total":559.80,"criadoEm":"2026-11-27T18:00:00Z"}
```

### Pagamentos simulados

| Método | Rota | Acesso |
|---|---|---|
| GET | `/pagamentos` | ADMIN |
| GET | `/pagamentos/{id}` | ADMIN ou proprietário do pedido |
| POST | `/pagamentos` | Proprietário do pedido |

Request:
```json
{"pedidoId":104,"metodo":"PIX"}
```
Response:
```json
{"id":301,"pedidoId":104,"metodo":"PIX","valor":559.80,"status":"APROVADO","referencia":"SIM-PIX-301","mensagem":"Pagamento aprovado em ambiente de simulação","criadoEm":"2026-11-27T18:01:00Z"}
```

Métodos permitidos: `PIX`, `CARTAO`, `BOLETO`. Status de pagamento: `APROVADO`, `RECUSADO`, `PENDENTE`. Não receber nem persistir número de cartão, CVV ou senha bancária. O resultado simulado deve ser determinístico/configurável para permitir demonstrar os três resultados.

## 5. Regras de negócio obrigatórias

1. E-mail e CPF únicos; validar formato e dígitos do CPF.
2. Senhas com BCrypt (ou algoritmo adaptativo equivalente); nunca armazenar senha em texto puro.
3. ADMIN acessa recursos administrativos; CLIENTE só acessa seus dados e pedidos.
4. O servidor calcula subtotal, frete e total; nunca confiar nos valores enviados pelo navegador.
5. Validar produto ativo, preço atual e estoque no momento da criação do pedido.
6. Criar pedido, itens e movimentações de estoque em transação (`@Transactional`).
7. Baixar estoque somente conforme política de pagamento definida; para este projeto, reservar/baixar após aprovação é a opção recomendada. Liberar em cancelamento/expiração quando aplicável.
8. Registrar histórico para cada mudança de status.
9. Impedir transições inválidas: PENDENTE -> PAGO/CANCELADO; PAGO -> ENVIADO/CANCELADO (com regra de estorno); ENVIADO -> ENTREGUE. Ajustar conforme decisão de negócio.
10. Tratar duplicidade de requisição de pagamento/finalização com chave de idempotência.
11. Cliente não pode informar outro `clienteId` para criar pedido; identidade vem do token.
12. Erros padronizados com status HTTP e mensagem legível.

## 6. Segurança e configuração

- Spring Security + JWT; endpoints públicos limitados a cadastro, login e catálogo público.
- `BCryptPasswordEncoder` para senha.
- CORS permitindo somente a origem do Front-End nos ambientes configurados.
- Validar DTOs com `@Valid`, `@NotBlank`, `@Email`, `@Size`, `@Positive` e validação customizada de CPF.
- Nunca devolver `senhaHash` em respostas.
- Segredos e credenciais MySQL somente em variáveis de ambiente.
- Flyway para versionar schema; não depender de `ddl-auto=update` em produção.
- HTTPS no deploy, rate limit/login throttling e logs sem credenciais/tokens.

Variáveis esperadas:
```env
DB_URL=jdbc:mysql://localhost:3306/payload_express?createDatabaseIfNotExist=true
DB_USERNAME=payload_user
DB_PASSWORD=<secret>
JWT_SECRET=<secret-forte>
FRONTEND_ORIGIN=http://localhost:5173
```

## 7. Contrato de integração com o Front-End atual

O Front-End usa JSON Server na porta `3000`, com recursos `/produtos`, `/clientes`, `/pedidos`, `/pagamentos` e `/categorias`. Os principais campos de produto no mock são `codigo`, `nome`, `descricao`, `categoria`, `preco`, `quantidadeEmEstoque`, `imagem`, `ativo`. Pedidos e pagamentos usam o formato documentado no README do Front-End.

Para Spring Boot, configurar `VITE_API_URL=http://localhost:8080` e `VITE_API_MODE=spring`; o cliente HTTP acrescenta `/api`. O time deverá alinhar os DTOs/nomes e ajustar apenas os adaptadores em `front/src/services`, sem requisições HTTP diretamente nas páginas.

**Atenção:** login atual do Front-End é demonstração local e não consome autenticação do JSON Server. Ao integrar Spring Boot, implementar `authService` com `/auth/login`, `/auth/register`, `/auth/me` e `/auth/password`, substituir sessão demonstrativa por JWT e aplicar autorização real no servidor.

## 8. Critérios de aceite do Back-End

- Aplicação Spring Boot inicia conectada ao MySQL e migrations executam sem erro.
- CRUD de produtos e clientes testado.
- Login válido retorna token; senha incorreta retorna 401.
- Endpoints administrativos recusam CLIENTE (403).
- Cliente não acessa pedidos/endereço de outro usuário (403/404).
- Pedido valida estoque e recalcula preços no servidor.
- Pagamento simulado retorna aprovado, recusado ou pendente.
- Estoque e histórico são atualizados transacionalmente.
- OpenAPI/Swagger documenta endpoints e exemplos.
- Testes unitários e de integração cobrindo regras críticas.
