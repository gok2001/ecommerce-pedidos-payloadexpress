# Payload Express

Sistema de Gestão de Pedidos para e-commerce, desenvolvido como projeto acadêmico (ADS / SENAI SP). Tem uma loja para o cliente, um painel administrativo e uma API REST com autenticação.

## Estrutura do repositório

| Pasta | O que tem |
|---|---|
| `back/` | API em Java 17 + Spring Boot (`/api/v1`), Spring Security, JPA e Flyway. Veja o [guia de integração](docs/INTEGRACAO.md) para contratos e configuração. |
| `front/` | Loja e painel administrativo em React 18 + Vite. Veja o [README do front](front/README.md). |
| `docs/` | Guia de integração, especificação do back-end, revisão da integração e relatório técnico das Aulas 11 a 15. |
| `postman/` | Coleção do Postman com login por cookie, CSRF e checkout idempotente. |
| `mock-api/` | Base demonstrativa anterior (json-server), mantida só como referência. Não é necessária para a integração real. |
| `.github/` | Workflow de CI (`workflows/ci.yml`) e template de Pull Request. |

## Funcionalidades

- Cadastro e login de clientes (sessão por cookie HttpOnly, com proteção CSRF).
- Catálogo de produtos com categorias, filtros e paginação.
- Carrinho e checkout com PIX, cartão ou boleto (pagamento simulado).
- Checkout idempotente: repetir a mesma compra com a mesma chave não cria um segundo pedido.
- Controle de estoque, com baixa na compra e estorno no cancelamento.
- Painel administrativo para produtos, clientes, pedidos e pagamentos.
- Perfis `ADMIN` e `CLIENTE`, com as permissões conferidas no servidor.

## Como executar

Requisitos: JDK 17, Maven, Node.js 20.19+ ou 22.12+ e npm.

Terminal 1, a API:

```bash
cd back
mvn spring-boot:run
```

Terminal 2, o front-end:

```bash
cd front
npm ci
cp .env.example .env
npm run dev
```

- API: `http://localhost:8080/api/v1`
- Front-end: `http://localhost:5173`

O perfil padrão do back-end usa H2 em memória e Flyway, então os dados se perdem ao encerrar a aplicação. Use `localhost` no front e no back (misturar com `127.0.0.1` quebra os cookies).

Não existem senhas padrão. Para criar o administrador inicial, defina `ADMIN_EMAIL` e `ADMIN_PASSWORD` (mínimo de 8 caracteres) antes de subir o back-end e retire essas variáveis depois do primeiro uso. Clientes se cadastram pela própria interface.

Para rodar com MySQL, veja o [guia de integração](docs/INTEGRACAO.md).

## Testes e validação

```bash
mvn -f back/pom.xml clean verify
npm --prefix front test
npm --prefix front run lint
npm --prefix front run build
```

O back-end roda testes unitários e de integração e falha se a cobertura de linhas do JaCoCo ficar abaixo de 70%. O relatório fica em `back/target/site/jacoco/index.html`.

## Integração contínua

O workflow `.github/workflows/ci.yml` roda em todo push, em Pull Requests para a `main` e também manualmente. Ele tem dois jobs em paralelo:

- **Back-end:** `mvn clean verify` com Java 17 e publicação do relatório JaCoCo como artefato.
- **Front-end:** `npm ci`, `npm test`, `npm run lint` e `npm run build` com Node 22.

## Fluxo de trabalho

- A `main` recebe alterações só por Pull Request.
- Uma branch por funcionalidade e commits no padrão `tipo: descrição` (por exemplo `feat:`, `fix:`, `refactor:`, `test:`, `docs:`).
- O Pull Request usa o template de `.github/pull_request_template.md` e só é mesclado com o pipeline verde.

## Documentação

- [Guia de integração](docs/INTEGRACAO.md): contratos REST, segurança, migração do banco e testes com MySQL.
- [Especificação do back-end](docs/ESPECIFICACAO_BACKEND.md): documento anterior, mantido como referência histórica.
- [Revisão da integração](docs/REVISAO_INTEGRACAO.md)
- [Relatório das Aulas 11 a 15](docs/06-relatorio-aulas-11-15.md)
- [Identidade visual](VISUAL_IDENTIDADE_PX.md)

## Equipe

Guilherme Orige Kernbichler, João Paulo Arábia da Silva e Davi Livino Mazoti.