# Payload Express — Front-End

## Modo integrado com Spring Boot

Copie `.env.spring.example` para `.env` e execute:

```bash
npm install
npm run dev
```

O Back-End deve estar em `http://localhost:8080` com o perfil `dev`.

O Front-End utiliza JWT emitido por `/api/v1/auth/login` e `/api/v1/auth/register`, valida a sessão em `/api/v1/auth/me` e envia o token automaticamente nas chamadas da API.

## Modo alternativo JSON Server

Copie `.env.example` para `.env`, instale as dependências de `mock-api` e `front`, inicie o JSON Server e depois o Vite. A autenticação nesse modo é apenas demonstrativa e local.
