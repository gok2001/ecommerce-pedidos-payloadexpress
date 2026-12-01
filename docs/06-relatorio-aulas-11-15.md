# Relatório técnico de migração, integração e API (Aulas 11, 13, 14 e 15)

## Escopo e estado de validação

O repositório partia de um domínio Java executado por uma classe main, com testes unitários. Esta entrega mantém as regras e as classes existentes e acrescenta a persistência JPA, serviços, API HTTP, testes de integração e CI.

Execução registrada pelo GitHub Actions em 1/12/2026: mvn clean verify terminou com sucesso. JaCoCo mediu 462 linhas cobertas de 556 (83%); os ramos ficaram em 64%. O build verifica automaticamente o mínimo de 70% de linhas e publica o HTML como artefato relatorio-jacoco.

## Aula 11 — integração e decisões de dublês

| Pacote | Linhas cobertas | Cobertura de linhas | Cobertura de ramos |
|---|---:|---:|---:|
| modelo | 284/356 | 80% | 63% |
| servico | 86/92 | 94% | 50% |
| api | 24/25 | 96% | n/a |
| api.erro | 8/16 | 50% | 0% |
| excecao | 18/23 | 78% | n/a |
| util | 27/27 | 100% | 72% |
| api.dto | 10/10 | 100% | n/a |
| aplicação | 5/7 | 71% | 100% |

As lacunas mais importantes são os ramos de erro do advice (500 e método HTTP não permitido) e caminhos menos comuns de transição do domínio. O pacote api.erro tem somente 16 linhas contabilizadas, então sua cobertura baixa não derruba o total abaixo do limite; o JaCoCo mantém visível essa lacuna. A cobertura de ramos total de 64% é um alvo claro para a próxima rodada de testes.

O workflow executa os testes unitários e de integração e gera relatórios nas fases test e verify. O segundo inclui a execução Failsafe dos testes terminados em IT.

| Colaborador | Escolha | Justificativa |
|---|---|---|
| Produto no fluxo de pedido | Real | É rápido, determinístico e pertence ao domínio da equipe. |
| Formas Pix e boleto | Reais para as regras de domínio; gateway externo dublado | Validações e comprovante são internas; autorização externa não existe nesta simulação. |
| Gateway de cartão | Dublê Mockito no teste | Evita chamadas externas, instabilidade e cobrança; verifica argumentos e efeitos. |
| Repositório | Real com H2 no perfil de teste | O objetivo é atravessar o fluxo de persistência e relacionamento JPA. |
| Data do pedido | Valor explícito enviado no DTO | Evita que a regra dependa do relógio do sistema; teste usa uma data conhecida. |

## Aulas 11 e 13 — integração, CRUD e decisões de persistência

| Relação/operação | Política adotada | Justificativa |
|---|---|---|
| Pedido → itens | CASCADE + orphanRemoval | Item não existe fora do pedido; atualizar/substituir os itens remove os órfãos. |
| Cliente → pedidos | Soft delete | Pedido conserva o CPF e o histórico; excluir logicamente não quebra referências. |
| Produto referenciado por pedido | Soft delete (campo ativo) | Preserva a referência e os dados históricos do item. |
| Produto sem vendas | Soft delete também | A mesma operação é previsível; uma futura restauração pode reativar o cadastro. |
| Pedido pago | Exclusão bloqueada; cancelamento permitido apenas enquanto pendente e não pago | Pedido pago é registro histórico e não pode desaparecer. |

Create, read, update e delete são expostos para Produto, Cliente, Pedido e ItemPedido (itens por meio do pedido e sua coleção). Atualizações e exclusões operam sobre um identificador carregado pelo repositório; identificador inexistente é convertido em 404. As operações de serviço usam uma única transação Spring/JPA e configuram rollback também para exceções de negócio checked. A branch main não continha DAOs JDBC para migrar; a entrega implementa diretamente a camada Spring Data exigida na Aula 14, sem manter uma segunda camada de persistência.

A cobertura de integração inclui cadastro de cliente, produto e pedido, reserva de estoque, pagamento aprovado e recusado, situações do pedido e do pagamento e chamadas HTTP de CRUD. O gateway é dublado com Mockito; verify confirma a chamada aprovada e verify(..., never()) prova que o comprovante não é consultado após uma recusa. As asserções relacionadas são agrupadas com assertAll.

## Aula 14 — migração para Spring Boot

- GroupId: com.senai.ecommerce; Java 17.
- Produto, Cliente, Pedido e ItemPedido são entidades JPA. Pedido/Cliente e Pedido/ItemPedido usam ManyToOne/OneToMany; itens têm cascade e orphanRemoval.
- Repositórios são interfaces Spring Data JpaRepository; regras e orquestração ficam em serviços.
- Controladores e serviços recebem dependências por construtor.
- Serviços declaram transações; consultas de listagem e busca usam readOnly.
- Perfil padrão usa H2 para execução local; test usa banco isolado; prod exige DB_URL, DB_USERNAME e DB_PASSWORD e usa Hibernate validate.
- As validações do domínio continuam ativas e DTOs validam a entrada HTTP.

Comparação do tamanho do backend: a branch main tinha 1.185 linhas Java em src/main/java; a versão migrada tem 1.806 linhas (acréscimo líquido de 621), incluindo DTOs, controladores, serviços, repositórios, tratamento de erros e configuração. A estrutura em camadas acrescenta código de contrato e orquestração; as decisões de domínio permanecem nas entidades.

| Responsabilidade | Framework ou aplicação | Decisão |
|---|---|---|
| Criar e conectar serviços | Spring | Injeção por construtor e repositórios gerenciados pelo contexto. |
| Validar preço positivo | Ambos | DTO rejeita entrada inválida; domínio também protege a regra fora do HTTP. |
| Controlar transação e rollback | Spring | @Transactional nos serviços e rollback para exceções de negócio. |
| Baixar e repor estoque | Aplicação | A regra permanece no domínio Produto/Pedido. |
| Gerar SQL | Spring Data JPA/Hibernate | Repositórios fornecem CRUD e o provedor gera SQL. |
| Definir composição | Aplicação | ItemPedido pertence ao pedido; CASCADE e orphanRemoval refletem essa regra. |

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

A validação do limite de 70% usa o pacote inteiro e falha em mvn verify se a cobertura de linhas cair abaixo do limite. A métrica registrada está acima do mínimo; ramos não cobertos estão discriminados na tabela para orientar a continuação.

Credenciais do perfil de produção são externas. Não coloque segredos no repositório.


## Registro de teste cruzado (Aula 13)

A revisão independente por uma segunda equipe ainda precisa ser realizada; nenhum achado externo foi fornecido para registrar. Para orientar o teste cruzado, validar: bloqueio de exclusão de pedido pago; conservação do pedido após soft delete de cliente/produto; retorno 404 para identificador inexistente; rollback quando faltar estoque; e isolamento do fluxo de pagamento recusado. Registrar aqui os achados recebidos antes da entrega final.
