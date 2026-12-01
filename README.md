# Payload Express

<<<<<<< HEAD
Projeto acadêmico de gestão de pedidos para e-commerce.

- `front/`: React + Vite — loja virtual e painel administrativo.
- `mock-api/`: JSON Server — API simulada e persistência local para desenvolvimento.
- `back/`: código Java existente; integração Spring Boot ainda pendente.

Consulte `front/README.md` para requisitos, execução, contas de demonstração, rotas e integração futura.
=======
Atividade da Unidade Curricular Desenvolvimento Back-end (SENAI), implementada pela equipe Payload Express.

## Tecnologias

- Java 17 e Maven
- Spring Boot 3.5
- Spring Data JPA / Hibernate
- H2 para desenvolvimento local e testes; MySQL para perfil de produção
- JUnit 5, Mockito e JaCoCo
- GitHub Actions

## Executar

A aplicação usa H2 em memória por padrão, então pode ser iniciada sem instalar ou configurar um banco:

    cd back
    mvn spring-boot:run

Execute testes unitários, de integração e gere o relatório de cobertura:

    mvn clean verify

O HTML de cobertura estará em back/target/site/jacoco/index.html. O workflow do GitHub também publica o diretório como artefato da execução.

Para produção, configure as variáveis DB_URL, DB_USERNAME e DB_PASSWORD e inicie com o perfil prod. Esse perfil valida o schema existente e não armazena credenciais no repositório.

## API REST

A API usa prefixo /api/v1 e DTOs para entrada e saída.

| Recurso | Endpoints |
|---|---|
| Produtos | GET/POST /api/v1/produtos e GET/PUT/DELETE /api/v1/produtos/{codigo} |
| Clientes | GET/POST /api/v1/clientes e GET/PUT/DELETE /api/v1/clientes/{documento} |
| Pedidos | GET/POST /api/v1/pedidos e GET/PUT/DELETE /api/v1/pedidos/{numero} |
| Pagamento simulado | POST /api/v1/pedidos/{numero}/pagamento |

Listas aceitam page, size e sort. POST retorna 201 com Location; DELETE retorna 204; erros usam um corpo padronizado e status 400, 404, 409 ou 5xx conforme a situação.

A coleção exportada do Postman está em postman/ecommerce-pedidos-payloadexpress.postman_collection.json. As decisões de persistência e os critérios de avaliação das Aulas 11 a 15 estão registrados em docs/06-relatorio-aulas-11-15.md.

## Decisões do domínio

- Exclusão de Cliente e Produto é lógica, preservando pedidos e histórico.
- Itens são composição do pedido; cascade e orphanRemoval removem os itens junto com o pedido.
- Pedido pago não pode ser excluído. O cancelamento devolve o estoque apenas em pedido ainda pendente e não pago.
- Regras de domínio ficam nas entidades; coordenação e transações ficam nos serviços; HTTP fica nos controladores.

## Estrutura

- back/src/main/java: domínio, repositórios, serviços, DTOs, controladores e tratamento de erros
- back/src/test/java: testes unitários e testes de integração terminados em IT
- back/src/main/resources: configuração dos perfis local, teste e produção
- .github/workflows/ci.yml: build, testes e publicação do relatório JaCoCo
- postman/: coleção de requisições REST exportada
- docs/: decisões de migração, persistência, cobertura e contrato REST
>>>>>>> 3c84142026b8b0d2f8b6ad958de99c4297fbf143


## Atualização funcional do Front-End

Esta atualização acrescenta validações ao cadastro, alternância de visibilidade de senha,
tela inicial de recuperação de acesso (dependente de endpoint/e-mail no Back-End),
edição básica dos dados da conta, detalhes expansíveis dos pedidos e verificações de
quantidade no carrinho. O modo Spring utiliza `/api/auth/login` e `/api/auth/register`.

**Limites conhecidos:** no modo JSON Server a autenticação continua demonstrativa e não
é segura para produção. A recuperação de senha apenas apresenta o fluxo preparado; o
envio de e-mail e a redefinição dependem do Back-End. O checkout JSON Server continua
sendo uma simulação sem transação atômica; o Back-End deve validar preço/estoque e
concluir pedido, pagamento e baixa de estoque em uma única transação. Frete permanece
"A combinar" até definição da regra/serviço.
