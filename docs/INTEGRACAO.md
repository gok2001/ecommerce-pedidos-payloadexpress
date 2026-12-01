# Integração frontend/backend

Este guia implementa o documento de 30/11/2026 de `.codex-context/` e registra as decisões aprovadas: `/api/v1`, sessão segura, chaves existentes e fluxo PROCESSANDO. Substitui contratos divergentes da especificação anterior, preservada como referência histórica.

## Arquitetura e dependências

Controllers lidam com HTTP, serviços coordenam transações/regras e repositórios acessam o banco. Entidades mantêm as regras de domínio. DTOs preservam camelCase em português. Java 17 e a versão Spring Boot do projeto foram mantidos.

Dependências acrescentadas: Spring Security (sessão, autorização, CSRF e BCrypt), Flyway Core/MySQL (evolução segura do schema) e spring-security-test (testes de autenticação e CSRF). O frontend usa fetch e node:test, sem novas dependências. O repositório de idempotência usa JdbcTemplate parametrizado, na mesma transação JPA, para a chave composta.

## Configuração

| Variável | Uso |
|---|---|
| `DB_URL` | URL JDBC MySQL; exemplo `jdbc:mysql://localhost:3306/payload_express?connectionTimeZone=UTC` |
| `DB_USERNAME`, `DB_PASSWORD` | Credenciais externas do banco |
| `FRONTEND_ORIGIN` | Origens exatas separadas por vírgula; padrão `http://localhost:5173` |
| `SESSION_COOKIE_SECURE` | `false` no HTTP local e `true` em produção HTTPS |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Provisionamento explícito inicial, sem valores padrão |
| `VITE_API_URL` | Origem da API, sem `/api/v1`; padrão `http://localhost:8080` |
| `VITE_API_MODE` | `spring` para a integração real |

```bash
mvn -f back/pom.xml spring-boot:run -Dspring-boot.run.profiles=prod
```

Exporte as variáveis antes de iniciar; arquivos `.env` não são carregados automaticamente pelo Java. Não versione credenciais. Frontend e API precisam usar o mesmo site para `SameSite=Lax`; em produção, publique-os no mesmo site via proxy HTTPS. Não habilitar CORS genérico com credenciais.

O perfil dev usa H2 volátil; test usa H2 isolado; prod usa MySQL. Sessões ficam na memória do servidor, expiram após 30 minutos de inatividade e terminam ao reiniciar o backend. Não há renovação JWT, pois a estratégia aprovada foi sessão. Reinícios exigem novo login. Não há suporte a múltiplas instâncias sem armazenamento compartilhado de sessão.

## Autenticação e proteção

1. `GET /api/v1/auth/csrf`: obter `{token,headerName}` e conservar os cookies recebidos.
2. `POST /auth/register` ou `/auth/login`: enviar cookie e header `X-CSRF-TOKEN`.
3. Após autenticar, obter novo token CSRF; o anterior é removido e o identificador de sessão é rotacionado.
4. `GET /auth/me`: restaurar usuário após F5.
5. `POST /auth/logout`: enviar CSRF; servidor invalida sessão e expira cookie.

Cadastro: `{nome,email,cpf,telefone,senha}`. Login: `{email,senha}`. Resposta: `{id,nome,email,role,clienteId}`. Senhas têm mínimo de 8 caracteres e máximo de 72 bytes UTF-8; só hashes BCrypt são persistidos. Papel público é sempre CLIENTE. Requisições JSON são limitadas a 64 KiB, incluindo corpos sem Content-Length.

O cookie de sessão é HttpOnly, SameSite=Lax e Secure em produção. O cliente HTTP usa `credentials: include`. Nenhuma autorização depende de payload_user, botões ocultos ou role enviado pelo navegador. A atividade do usuário/cliente é revalidada nas requisições, bloqueando sessões de clientes inativados.

Cadastro administrativo cria apenas o registro do cliente. Clientes legados não ganham senha ou acesso automaticamente. Não vincular conta pública a CPF/e-mail já cadastrado sem processo explícito de verificação de identidade. Recuperação/provisionamento de credenciais de clientes legados e envio de e-mails ficam fora desta entrega.

## Contratos REST

Todas as rotas abaixo recebem prefixo `/api/v1`.

| Método e rota | Acesso / resultado |
|---|---|
| GET `/auth/csrf` | Público, token CSRF |
| POST `/auth/register` | Público + CSRF, 201 + usuário e cookie |
| POST `/auth/login` | Público + CSRF, 200 + usuário e cookie |
| GET `/auth/me` | Autenticado, usuário |
| POST `/auth/logout` | Autenticado + CSRF, 204 |
| GET `/produtos`, `/produtos/{codigo}` | Público: ativos; ADMIN: todos |
| POST `/produtos` | ADMIN, 201 + Location |
| PUT `/produtos/{codigo}` | ADMIN, 200; código imutável |
| DELETE `/produtos/{codigo}` | ADMIN, inativação, 204 |
| GET `/categorias` | Público, array de nomes |
| GET/POST `/clientes` | ADMIN, página / criação 201 |
| GET/PUT `/clientes/{documento}` | ADMIN ou proprietário; CPF imutável |
| DELETE `/clientes/{documento}` | ADMIN, inativação, 204 |
| GET `/pedidos` | ADMIN, página |
| GET `/pedidos/meus` | Cliente vinculado, página própria |
| GET `/pedidos/{numero}` | ADMIN ou proprietário |
| POST `/pedidos` | CLIENTE, checkout atômico, 201 + Location |
| PATCH `/pedidos/{numero}` | ADMIN, `{status}`, 200 |
| GET `/pagamentos` | ADMIN, página |

Listagens usam Spring Page com `content`, `totalPages`, `totalElements`, `number` e `last`. Serviços React percorrem todas as páginas, em lotes de 100. Categorias retornam array. Produtos aceitam `nome`, `categoria`, `ativo`, `page`, `size`, `sort`; público não pode usar filtros para obter inativos.

Produto request: `{codigo,nome,descricao,categoria,preco,quantidadeEmEstoque,imagem,ativo}`. Categoria é resolvida pelo nome sem diferenciar maiúsculas/minúsculas; se inexistente, é criada na operação ADMIN. Sem categoria, usa Outros. Preço deve ser positivo, com até duas casas decimais; imagem é opcional e aceita HTTP/HTTPS. Resposta acrescenta `id=codigo`.

Cliente request: `{nome,cpf,email,telefone,endereco?}`; `documento` também é aceito para compatibilidade. Resposta: `{id,cpf,nome,email,telefone,endereco,ativo,criadoEm}`. `id=documento`, sem mudar as chaves do banco; apenas ADMIN ou proprietário têm acesso a esses identificadores. E-mails são normalizados para minúsculas e CPF/telefone para dígitos. Atualização de nome/e-mail sincroniza a conta vinculada; a sessão usa o UUID imutável do usuário e permanece vinculada à mesma conta após mudança de e-mail. O perfil e a atividade são revalidados a cada requisição.

Checkout exige `Idempotency-Key` no formato UUID canônico:

```json
{"endereco":"Rua A, 10, Centro, Cidade, CEP","formaPagamento":"PIX","itens":[{"produtoId":"PROD001","quantidade":2}]}
```

Resposta do pedido: `{id,clienteId,clienteNome,clienteEmail,itens,subtotal,total,formaPagamento,status,pagamento,endereco,dataCriacao,dataLegada,legado,comprovante}`. Item: `{produtoId,nome,quantidade,precoUnitario,subtotal,snapshotReconstruido}`. Pagamento: `{id,pedidoId,metodo,valor,status,data,referencia}`. Valores monetários são numéricos; instantes novos usam ISO-8601 UTC. Frete é zero.

## Transações e idempotência

A identidade vem da sessão; preços vêm dos produtos. Valores/identidade adicionais enviados pelo navegador não têm autoridade. Produtos repetidos são consolidados; produtos são bloqueados em ordem de código. Ajustes administrativos usam o mesmo bloqueio. Checkout faz validação, baixa, pedido, snapshots, pagamento e auditoria na mesma transação, com rollback para exceções checked e unchecked.

O registro de idempotência tem chave `(usuario_id,chave)` e referência única ao pedido. O bloqueio do usuário serializa checkouts concorrentes da mesma conta; READ_COMMITTED permite enxergar a chave confirmada pela transação anterior no MySQL. Conteúdo normalizado recebe SHA-256. Mesma chave/conteúdo devolve o mesmo pedido sem novos efeitos; conteúdo diferente retorna 409. Falhas não gravam a chave, permitindo repetir. A interface conserva a chave após erro ou resposta perdida e remove após confirmação. Não há expurgo automático das chaves nesta entrega.

Estados:

- PIX/CARTAO: pagamento APROVADO; pedido PROCESSANDO.
- BOLETO: pagamento PENDENTE; pedido PENDENTE, com baixa/reserva de estoque.
- ADMIN confirma boleto pendente com PATCH PROCESSANDO, aprovando a simulação na mesma transação.
- PROCESSANDO → ENVIADO → ENTREGUE.
- PENDENTE não pago → CANCELADO: reposição uma vez, movimentação ESTORNO e pagamento CANCELADO.
- Repetir o estado atual não gera novo efeito; outras transições incompatíveis retornam 409.

Não há exclusão física de pedido pela API integrada, edição de itens após checkout ou endpoint público independente que aceite aprovação financeira do navegador. Operações antigas PUT/DELETE de pedidos e POST de pagamento foram substituídas por checkout e PATCH de estado. Histórico de estados, pagamentos e movimentações é preservado. Não há estorno de pedido pago nem expiração automática de boleto nesta entrega.

## Migração do banco existente

V1 reproduz `schema.sql`; V2 acrescenta tabelas/campos sem trocar chaves; V3 acrescenta a versão de produtos e persiste subtotal/total calculados dos snapshots existentes. `spring.sql.init.mode=never` e `ddl-auto=validate`; Flyway é a única fonte de evolução. A aplicação recusa banco não vazio sem histórico Flyway.

Para banco antigo: faça backup, restaure em uma cópia e confira estrutura/constraints contra V1. Somente se corresponder ao schema original, execute uma inicialização controlada com `SPRING_FLYWAY_BASELINE_ON_MIGRATE=true` e `SPRING_FLYWAY_BASELINE_VERSION=1`, apontando DB_URL para a cópia. Depois remova essas duas variáveis e valide migrations, contagens e relacionamentos. Repita o procedimento no banco de destino apenas após validar a cópia. Não marque um schema divergente como versão 1.

DDL MySQL não garante rollback integral de migrations; backup é obrigatório antes da evolução. Se existirem e-mails equivalentes que diferem apenas em caixa/espaços, normalize e resolva conflitos explicitamente antes de habilitar contas. Não corrigir conflitos apagando registros automaticamente.

Legado: `criado_em` permanece null quando o horário original é desconhecido; `dataLegada` preserva o dia informado. Nome de item antigo é preenchido com o nome disponível e `snapshotReconstruido=true`. Comprovantes e estados antigos ficam intactos. Nenhum pagamento ou movimento antigo é inventado. Indicadores financeiros por método só incluem pagamentos registrados; receita de pedidos inclui estados confirmados, inclusive legados, sem somar novamente os pagamentos.

## Validação

```bash
mvn -f back/pom.xml clean verify
npm --prefix front test
npm --prefix front run lint
npm --prefix front run build
```

Testes cobrem autenticação/CSRF, propriedade, permissões, cancelamento, snapshots, cálculo no servidor, concorrência, idempotência, rollback e migração de V1 com dados. `PedidoFluxoIT` mantém testes de pagamento recusado com gateway Mockito. A alteração do teste de endereço acompanha a decisão de permitir cadastro sem endereço, exigindo-o no checkout.

Para testar MySQL, use dois bancos descartáveis vazios, nunca o banco de desenvolvimento/produção:

```bash
mvn -f back/pom.xml clean verify \
  -Dspring.datasource.url="$TEST_DB_URL" \
  -Dspring.datasource.username="$TEST_DB_USER" \
  -Dspring.datasource.password="$TEST_DB_PASSWORD" \
  -Dtest.migration.url="$TEST_MIGRATION_URL" \
  -Dtest.migration.user="$TEST_DB_USER" \
  -Dtest.migration.password="$TEST_DB_PASSWORD"
```

O segundo banco recebe o schema legado, baseline explícito e migrations posteriores. Use bancos novos para cada execução dessa validação. O teste concorrente usa requisições/transações independentes; o teste de falha do pagamento confirma rollback após persistência inicial do pedido.

Homologação no navegador: cadastrar, autenticar, F5, comprar com os três métodos, acompanhar pedidos, sair, entrar como ADMIN, editar/inativar/reativar produto, confirmar boleto, enviar/entregar e cancelar pendente. Conferir erros sem perda do carrinho e indicadores com mais de 20 registros.

Fora do escopo: gateway, dados bancários, frete externo, emissão fiscal, e-mails e importação automática do mock.

## Resultado da validação inicial — 01/12/2026 (antes da revisão)

- Java 17.0.21: `clean verify` aprovado com H2; `verify` aprovado com MySQL 9.7.4 isolado em /tmp.
- 85 testes unitários e 16 testes de integração aprovados em cada suíte, sem falhas ou testes ignorados.
- Cobertura JaCoCo de linhas: 706/828 (85.27%), acima do mínimo de 70% mantido no projeto.
- 7 cenários de serviços/indicadores do frontend aprovados com node:test; build e lint concluídos.
- 28 requisições HTTP reais aprovadas, incluindo cookie HttpOnly, rotação de CSRF, CORS, cadastro, sessão, checkout idempotente, autorização e estados. Módulo JSX integrado servido pelo Vite com sucesso.
- `git diff --check` sem problemas de whitespace.
- Avisos remanescentes: dois de Fast Refresh nos contextos React; bundle acima de 500 kB no Vite. Flyway avisa que o MySQL 9.7 usado nesta máquina é mais novo que sua faixa formalmente testada; migrations e testes passaram nessa instância.
- Homologação visual não executada: o host da ferramenta de navegador estava indisponível. O roteiro acima permanece para conferência visual.
- Nenhum banco pessoal ou de produção foi acessado; não foram realizados commit, push, merge ou PR.

## Ajustes após revisão

A identidade das sessões passou de e-mail para UUID imutável. Permissões de sessões existentes acompanham o perfil atual do banco. A mudança evita que reutilização de um e-mail possa trocar o dono da sessão.

Produtos retornam `versao`. PUT exige a versão lida no GET; se outra operação alterou preço/estoque/atividade, retorna 409 e o administrador deve recarregar o cadastro. Isso evita que um formulário anterior à venda reponha estoque acidentalmente. O frontend envia o campo recebido na listagem; o Postman consulta a versão antes de editar. Chamadores internos antigos continuam com overload de DTO, mas o contrato HTTP exige versão.

Jackson rejeita números fracionários para quantidades inteiras. Mídia incorreta retorna 415. E-mail é normalizado antes da validação e duplicidades entre cadastros/contas são rejeitadas. Telefone tem tamanho limitado e aceita apenas números e caracteres de formatação. Produtos não aceitam separadores de URL no código. Subtotal e total são persistidos; total acima da precisão monetária retorna 400 com rollback.

Atualizações justificadas pela auditoria npm: React Router DOM 7.18.7, Vite 7.3.8, plugin React 5.2 e cross-spawn transitivo corrigido. React permanece na versão 18. O frontend exige Node 20.19+ ou 22.12+; CI usa Node 22. Nenhuma dependência de aplicação ou testes foi acrescentada para essas correções. Compatibilidade de React Router: [guia oficial](https://reactrouter.com/7.18.7/upgrading/v6). Requisitos do Vite: [guia oficial](https://v7.vite.dev/guide/migration).

Consulte a matriz completa de requisitos e evidências em [REVISAO_INTEGRACAO.md](REVISAO_INTEGRACAO.md). A homologação em navegador continua distinta dos testes de renderização SSR e das chamadas HTTP.
