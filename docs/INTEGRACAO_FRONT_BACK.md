# Integração Front-End / Back-End — Payload Express

## Configuração local

- Front-End: `VITE_API_URL=http://localhost:8080`, `VITE_API_MODE=spring`.
- Back-End: Spring Boot na porta `8080`, perfil `dev` (H2 em memória).
- Prefixo REST: `/api/v1`.
- CORS de desenvolvimento: `http://localhost:5173`.

## Autenticação e autorização

O cadastro público `POST /auth/register` cria o `Cliente` e um `Usuario` vinculado. A senha é armazenada como hash BCrypt; a resposta contém um JWT. O login `POST /auth/login` valida o e-mail/senha e emite outro JWT. As chamadas protegidas enviam `Authorization: Bearer <token>`.

`GET /auth/me` valida a sessão no carregamento da aplicação. Os perfis são `ADMIN` e `CLIENTE`. O catálogo GET de produtos é público; as operações administrativas exigem perfil `ADMIN`. O cliente acessa somente o próprio cadastro e os próprios pedidos por `/clientes/me` e `/pedidos/meus`.

Contas locais do perfil `dev`:

- `admin@payloadexpress.com` / `admin123` — administrador.
- `cliente@payloadexpress.com` / `123456` — cliente de demonstração.

As senhas demonstrativas podem ser alteradas pelas variáveis `PAYLOAD_ADMIN_PASSWORD` e `PAYLOAD_DEMO_CLIENT_PASSWORD`. Para perfil `prod`, configure também `JWT_SECRET` com uma chave Base64 de pelo menos 256 bits.

## Adaptadores do Front-End

`front/src/services/storeService.js` continua traduzindo os nomes do contrato Spring para os modelos usados nas telas React.

| Tela/recurso | Contrato Spring | Adaptação da interface |
|---|---|---|
| Produtos | `/produtos`, chave `codigo` | `id = codigo`; preço, estoque, categoria e imagem |
| Clientes | `/clientes`, chave `documento` | `id = documento`; `cpf = documento` |
| Conta do cliente | `/clientes/me` | Consulta/atualização do próprio cliente |
| Pedidos administrativos | `/pedidos` | `numero -> id`; `valorTotal -> total`; `situacao -> status` |
| Pedidos do cliente | `/pedidos/meus` | Retorna apenas os pedidos do usuário autenticado |
| Itens do pedido | `codigoProduto`, `precoPraticado` | `produtoId`, `precoUnitario` |
| Pagamentos | `/pagamentos` | Lista registros independentes de tentativas de pagamento |
| Status | `/pedidos/{numero}/status` | Transições validadas pelo domínio do Back-End |

## Fluxo de checkout

1. O cliente autenticado envia o CPF vinculado à própria conta, o endereço de entrega, códigos dos produtos e quantidades.
2. O Back-End valida a identidade, consulta os preços atuais, valida estoque e cria o pedido em transação.
3. O endereço informado é salvo em `pedidos.endereco_entrega`, independente do endereço cadastrado no cliente.
4. O pagamento simulado gera um registro em `pagamentos` com método, valor, situação, data e comprovante (quando aprovado).
5. PIX/cartão podem ser aprovados pelo simulador; boleto fica pendente. Nenhum serviço bancário externo é chamado.
6. O histórico do cliente é consultado por `/pedidos/meus`; o painel administrativo consulta `/pagamentos`.

## Entidades adicionadas sem reestruturar o domínio

- `Usuario`: nova entidade mínima para credenciais, hash da senha, perfil e vínculo opcional com `Cliente`.
- `Pagamento`: novo registro de cada tentativa de pagamento vinculado a `Pedido`.
- `Pedido.enderecoEntrega`: snapshot do endereço escolhido no momento da compra.

As classes preexistentes `Cliente`, `Pedido`, `PedidoService`, controllers e repositórios foram mantidas e ampliadas apenas nos pontos necessários.

## Migração MySQL

O perfil dev cria o schema H2 automaticamente. Em uma base MySQL existente, faça backup e execute uma única vez `back/mysql-migration-v3-auth-order-address-payments.sql`, além de `back/mysql-migration-v2-product-metadata.sql` se as colunas de categoria e imagem ainda não existirem. O perfil prod usa `ddl-auto=validate` e não altera automaticamente uma base existente.

## Limites

- Recuperação de senha por e-mail ainda não está conectada a serviço de envio.
- Pagamentos são simulados e não possuem integração com banco/adquirente.
- Categorias continuam como campo de texto do produto.
- O fluxo de cancelamento/estorno segue as regras já existentes no domínio.
