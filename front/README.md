# Frontend Payload Express

React 18, Vite, React Router 7, Bootstrap, Lucide e Recharts. A API real usa sessão por cookie HttpOnly; nenhum token de autenticação é armazenado no localStorage.

```bash
npm ci
cp .env.example .env
npm run dev
```

```env
VITE_API_URL=http://localhost:8080
VITE_API_MODE=spring
```

O cliente HTTP acrescenta `/api/v1`, envia cookies e obtém o CSRF em `/auth/csrf` antes das escritas. Use `localhost` tanto no frontend quanto no backend; misturar `127.0.0.1` e `localhost` altera o comportamento dos cookies.

- Crie conta com CPF válido, telefone com DDD e senha de pelo menos 8 caracteres (até 72 bytes UTF-8).
- Administrador é provisionado no backend por variáveis de ambiente.
- O carrinho continua no localStorage. Checkout envia somente itens, endereço e método; o servidor determina cliente, preços e totais.
- A chave de idempotência fica no navegador para repetir a mesma compra após perda da resposta.
- Pedidos próprios usam `/pedidos/meus`; operações administrativas exigem ADMIN na API.
- Pagamentos são simulados; frete não é cobrado nesta entrega.

```bash
npm test
npm run lint
npm run build
```

Os testes de serviços usam `node:test`, sem dependência adicional. Veja [o guia completo](../docs/INTEGRACAO.md).
