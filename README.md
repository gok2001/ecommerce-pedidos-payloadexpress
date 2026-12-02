# Payload Express

Projeto acadêmico de e-commerce com loja virtual, painel administrativo e API REST.

## Estrutura

- `front/`: React 18 + Vite, loja do cliente e painel administrativo.
- `back/`: Java 17 + Spring Boot 3.5, Spring Web, Spring Data JPA, validação e Spring Security.
- `mock-api/`: JSON Server para desenvolvimento isolado do Front-End.
- `postman/`: coleção de chamadas REST do Back-End.
- `docs/`: especificações e documentação técnica.

## Executar com o Back-End Spring Boot (integração principal)

### 1. Iniciar o Back-End

É necessário ter JDK 17 ou superior e Maven instalado.

```bash
cd back
mvn spring-boot:run
```

O perfil `dev` utiliza H2 em memória, cria o schema e carrega produtos e um cliente demonstrativo. Na inicialização, também são criadas as contas de demonstração com senhas criptografadas.

A API fica em `http://localhost:8080/api/v1`.

### 2. Configurar o Front-End

Na pasta `front`, copie `.env.spring.example` para `.env` (no Windows CMD: `copy .env.spring.example .env`). Depois execute:

```bash
npm install
npm run dev
```

A aplicação fica em `http://localhost:5173` e consumirá a API Spring. Não mantenha o JSON Server como fonte de dados neste modo.

### 3. Contas demonstrativas do perfil dev

- Administrador: `admin@payloadexpress.com` / `admin123`
- Cliente: `cliente@payloadexpress.com` / `123456`

Essas credenciais são apenas para o ambiente didático local. Altere-as por variáveis de ambiente antes de qualquer uso fora da máquina de desenvolvimento:

- `PAYLOAD_ADMIN_EMAIL`
- `PAYLOAD_ADMIN_PASSWORD`
- `PAYLOAD_DEMO_CLIENT_PASSWORD`

### 4. Funcionalidades incluídas

- Cadastro de cliente com senha armazenada por BCrypt.
- Login com emissão de JWT e validação do token nas chamadas protegidas.
- Autorização por perfil `ADMIN` e `CLIENTE` nas rotas REST.
- Sessão mantida no navegador e validada novamente com `/auth/me` ao abrir a aplicação.
- Consulta e atualização do próprio cadastro pelo cliente, sem acesso à lista completa de clientes.
- Consulta do histórico de pedidos do próprio cliente.
- Endereço de entrega salvo individualmente em cada pedido, preservando o endereço utilizado em compras anteriores.
- Registro persistente de cada tentativa de pagamento, com método, valor, situação, data e comprovante quando aprovado.
- Pagamento inteiramente simulado: PIX e cartão podem ser aprovados pelo simulador; boleto permanece pendente. Não há conexão com bancos, adquirentes ou serviços financeiros.

O acesso de administração exige perfil `ADMIN`. A consulta de produtos permanece pública para permitir a navegação no catálogo sem login.

## Banco MySQL

O desenvolvimento usa H2. Para usar um MySQL existente, configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` e `JWT_SECRET` (chave codificada em Base64 com pelo menos 256 bits). Inicie com o perfil `prod`:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

Antes de iniciar a versão atualizada com uma base MySQL já existente, faça backup e execute uma única vez as migrações necessárias, na ordem:

1. `back/mysql-migration-v2-product-metadata.sql` — colunas de categoria e imagem dos produtos, caso ainda não tenham sido aplicadas.
2. `back/mysql-migration-v3-auth-order-address-payments.sql` — endereço por pedido e tabelas de usuário e pagamento.

Configure `CORS_ALLOWED_ORIGINS` com a origem do Front-End. A migração v3 foi feita para a estrutura MySQL anterior deste projeto e deve ser aplicada uma única vez.

## Contratos principais

- `POST /api/v1/auth/register` — cria cliente e credencial; retorna JWT.
- `POST /api/v1/auth/login` — autentica e retorna JWT.
- `GET /api/v1/auth/me` — valida o token e retorna o perfil.
- `GET/PUT /api/v1/clientes/me` — consulta e atualiza o cadastro do próprio cliente.
- `GET /api/v1/pedidos/meus` — lista apenas os pedidos do cliente autenticado.
- `POST /api/v1/pedidos` — cria pedido, incluindo `enderecoEntrega` e itens por código/quantidade.
- `POST /api/v1/pedidos/{numero}/pagamento` — executa a simulação e registra a tentativa.
- `GET /api/v1/pagamentos` — histórico independente de tentativas (admin).

As rotas administrativas de produtos, clientes, pedidos e pagamentos exigem JWT com perfil `ADMIN`. O cliente autenticado só acessa o próprio cadastro e seus próprios pedidos.

## Limites didáticos

- Não há recuperação automática de senha por e-mail. A tela de recuperação permanece informativa até que seja configurado um serviço de e-mail e o fluxo de redefinição.
- O pagamento é uma simulação de regras de negócio e persistência. Não inserir dados bancários ou dados reais de cartão.
- Não existe integração financeira externa nem confirmação bancária real.
- Categorias continuam como texto associado ao produto; não há CRUD independente de categorias.
- O fluxo de cancelamento/estorno segue as regras atuais do domínio; não existe estorno de pagamento já aprovado.

## Modo JSON Server (alternativo)

Copie `.env.example` para `.env` e mantenha `VITE_API_MODE=json-server`. Nesse modo, autenticação e dados são demonstrativos e não oferecem segurança de produção.

```bash
cd mock-api
npm install
npm start
```

Em outro terminal:

```bash
cd front
npm install
npm run dev
```
