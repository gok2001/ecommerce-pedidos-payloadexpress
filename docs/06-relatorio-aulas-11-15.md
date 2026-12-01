# Relatório técnico de migração, integração e API (Aulas 11, 13, 14 e 15)

## Escopo e estado de validação

O repositório partia de um domínio Java executado por uma classe main, com testes unitários. Esta entrega mantém as regras e as classes existentes e acrescenta a persistência JPA, serviços, API HTTP, testes de integração e CI.

O ambiente de edição não tinha Maven instalado; por isso, os números reais de cobertura e o resultado de mvn clean verify não foram presumidos. O workflow executa essa validação no GitHub e publica o relatório JaCoCo como artefato relatorio-jacoco. Use o HTML gerado pelo CI para preencher os percentuais medidos.

## Aula 11 — integração e decisões de dublês

O relatório JaCoCo e os percentuais por pacote são gerados pelo CI. A comparação numérica antes/depois depende de executar a suíte antiga como baseline e a suíte atual no mesmo ambiente; esse baseline não foi executado neste ambiente sem Maven. A análise por pacote deve ser completada após baixar o artefato do workflow.

## Aulas 11 e 13 — integração, CRUD e decisões de persistência

| Relação/operação | Política adotada | Justificativa |
|---|---|---|
| Pedido → itens | CASCADE + orphanRemoval | Item não existe fora do pedido; atualizar/substituir os itens remove os órfãos. |
| Cliente → pedidos | Soft delete | Pedido conserva o CPF e o histórico; excluir logicamente não quebra referências. |
| Produto referenciado por pedido | Soft delete (campo ativo) | Preserva a referência e os dados históricos do item. |
| Produto sem vendas | Soft delete também | A mesma operação é previsível; uma futura restauração pode reativar o cadastro. |
| Pedido pago | Exclusão bloqueada; cancelamento permitido apenas enquanto pendente e não pago | Pedido pago é registro histórico e não pode desaparecer. |

Create, read, update e delete são expostos para Produto, Cliente, Pedido e ItemPedido (itens por meio do pedido e sua coleção). Atualizações e exclusões operam sobre um identificador carregado pelo repositório; identificador inexistente é convertido em 404. As operações de serviço usam uma única transação Spring/JPA e configuram rollback também para exceções de negócio checked. A persistência substitui o DAO JDBC manual da etapa anterior: manter JDBC paralelo duplicaria a camada de dados e contrariaria a migração para Spring Data exigida na Aula 14.

A cobertura de integração inclui cadastro de cliente, produto e pedido, reserva de estoque, pagamento aprovado e recusado, e as situações do pedido e do pagamento. O gateway é dublado com Mockito; verify confirma a chamada aprovada e verify(..., never()) prova que o comprovante não é consultado após uma recusa. As asserções relacionadas são agrupadas com assertAll.

## Aula 14 — migração para Spring Boot

- GroupId: com.senai.ecommerce; Java 17.
- Produto, Cliente, Pedido e ItemPedido são entidades JPA. Pedido/Cliente e Pedido/ItemPedido usam ManyToOne/OneToMany; itens têm cascade e orphanRemoval.
- Repositórios são interfaces Spring Data JpaRepository; regras e orquestração ficam em serviços.
- Controladores e serviços recebem dependências por construtor.
- Serviços declaram transações; consultas de listagem e busca usam readOnly.
- Perfil padrão usa H2 para execução local; test usa banco isolado; prod exige DB_URL, DB_USERNAME e DB_PASSWORD e usa Hibernate validate.
- As validações do domínio continuam ativas e DTOs validam a entrada HTTP.

## Aula 15 — contrato REST e códigos HTTP

| Situação | Resposta |
|---|---:|
| Recurso inexistente | 404 |
| Corpo inválido ou falha de validação de entrada | 400 |
| Código/CPF/número duplicado, estoque insuficiente, pagamento recusado ou transição de estado inválida | 409 |
| Cadastro | 201 com cabeçalho Location |
| Exclusão | 204 |
| Falha inesperada | 500, sem expor detalhes internos |

A falha de conexão com o banco permanece 5xx: é falha operacional do servidor, não algo que o cliente possa corrigir. Todas as respostas de erro tratadas pelo advice usam timestamp, status, erro, mensagem e caminho, sem stack trace.

## Endpoints

| Recurso | Endpoints |
|---|---|
| Produtos | GET/POST /api/v1/produtos; GET/PUT/DELETE /api/v1/produtos/{codigo} |
| Clientes | GET/POST /api/v1/clientes; GET/PUT/DELETE /api/v1/clientes/{documento} |
| Pedidos | GET/POST /api/v1/pedidos; GET/PUT/DELETE /api/v1/pedidos/{numero} |
| Pagamento simulado | POST /api/v1/pedidos/{numero}/pagamento |

Listagens aceitam page, size e sort. Controladores recebem e retornam DTOs; nenhuma entidade JPA faz parte do contrato HTTP.

## Execução e relatório

Para rodar a aplicação local, acesse back e execute mvn spring-boot:run. H2 é o banco padrão em memória. Para compilar, executar os testes unitários e de integração e gerar o relatório, execute mvn clean verify.

O percentual deve ser lido no relatório back/target/site/jacoco/index.html. O limite de 70% não foi declarado como medido neste documento porque a suíte não pôde ser executada neste ambiente sem Maven. Analise linhas e ramos não cobertos por pacote no artefato do CI antes de registrar a avaliação final.

Credenciais do perfil de produção são externas. Não coloque segredos no repositório.


## Registro de teste cruzado (Aula 13)

A revisão independente por uma segunda equipe ainda precisa ser realizada; nenhum achado externo foi fornecido para registrar. Para orientar o teste cruzado, validar: bloqueio de exclusão de pedido pago; conservação do pedido após soft delete de cliente/produto; retorno 404 para identificador inexistente; rollback quando faltar estoque; e isolamento do fluxo de pagamento recusado. Registrar aqui os achados recebidos antes da entrega final.
