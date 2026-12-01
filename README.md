# Payload Express

Projeto acadêmico de gestão de pedidos para e-commerce.

- `front/`: React 18 + Vite, loja e painel administrativo.
- `back/`: Java 17 + Spring Boot, API REST `/api/v1`, Spring Security e JPA.
- `mock-api/`: base demonstrativa anterior, mantida como referência; não é necessária para a integração real.

## Execução local

Requisitos: JDK 17, Maven, Node.js 20.19+ ou 22.12+ e npm.

```bash
cd back
mvn spring-boot:run
```

O perfil padrão usa H2 em memória e Flyway. Os dados são perdidos ao encerrar a aplicação. Para persistência MySQL, consulte [o guia de integração](docs/INTEGRACAO.md).

Em outro terminal:

```bash
cd front
npm ci
cp .env.example .env
npm run dev
```

API: `http://localhost:8080/api/v1`; frontend: `http://localhost:5173`.
Cadastre uma conta de cliente pela interface. Não existem senhas demonstrativas padrão. Para criar o administrador inicial, forneça `ADMIN_EMAIL` e `ADMIN_PASSWORD` ao backend; retire essas variáveis após o primeiro provisionamento.

## Validação

```bash
mvn -f back/pom.xml clean verify
npm --prefix front test
npm --prefix front run lint
npm --prefix front run build
```

O backend executa testes unitários e de integração, com limite de cobertura JaCoCo de 70%. O relatório fica em `back/target/site/jacoco/index.html`.

Consulte [contratos, segurança, migração e testes MySQL](docs/INTEGRACAO.md). A coleção Postman em `postman/` inclui autenticação por cookie, CSRF e checkout idempotente.
