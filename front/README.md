# Front-end — Payload Express

Loja e painel administrativo do sistema de pedidos. React 18, Vite, React Router 7, Bootstrap, Lucide e Recharts.

## Como executar

Requisitos: Node.js 20.19+ ou 22.12+ e npm. O back-end precisa estar rodando (veja o [README geral](../README.md)).

```bash
cd front
npm ci
cp .env.example .env
npm run dev
```

O front sobe em `http://localhost:5173`.

### Variáveis de ambiente

```env
VITE_API_URL=http://localhost:8080
VITE_API_MODE=spring
```

`VITE_API_URL` é a origem da API, sem o `/api/v1` (o cliente HTTP acrescenta o prefixo). `VITE_API_MODE=spring` usa a API real.

Use `localhost` no front e no back. Misturar `127.0.0.1` e `localhost` muda o comportamento dos cookies.

## Scripts

| Comando | O que faz |
|---|---|
| `npm run dev` | servidor de desenvolvimento |
| `npm run build` | gera o build de produção em `dist/` |
| `npm run preview` | serve o build localmente |
| `npm run lint` | verifica o código com o ESLint |
| `npm test` | roda os testes (`node:test`, sem dependência extra) |

## Telas

| Rota | Tela | Acesso |
|---|---|---|
| `/loja` | catálogo de produtos | público |
| `/produto/:id` | detalhe do produto | público |
| `/carrinho` | carrinho | público |
| `/login`, `/cadastro` | entrada e criação de conta | público |
| `/checkout` | finalização da compra | logado |
| `/minha-conta`, `/meus-pedidos` | dados e pedidos do cliente | logado |
| `/admin` | painel com indicadores | ADMIN |
| `/admin/produtos`, `/admin/clientes`, `/admin/pedidos`, `/admin/pagamentos` | gestão | ADMIN |

## Como funciona

- **Autenticação:** sessão por cookie HttpOnly. Nenhum token de login fica no `localStorage`. O front obtém o CSRF em `/auth/csrf` antes de cada escrita e restaura o usuário com `/auth/me` ao recarregar a página.
- **Cadastro:** CPF válido, telefone com DDD e senha de 8 caracteres ou mais (até 72 bytes). O administrador é criado no back-end por variáveis de ambiente.
- **Carrinho:** fica no `localStorage`. O checkout envia só os itens, o endereço e a forma de pagamento; o servidor define cliente, preços e totais.
- **Idempotência:** a chave do checkout fica no navegador para repetir a mesma compra se a resposta se perder.
- **Pedidos do cliente:** usam `/pedidos/meus`. As operações administrativas exigem ADMIN na API, e esconder botões não substitui essa checagem.
- **Pagamentos:** simulados. O frete não é cobrado nesta entrega.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `src/pages` | telas (loja, dashboard e gestão de produtos, clientes, pedidos e pagamentos) |
| `src/components` | componentes reutilizáveis (header, sidebar, logo, cartões) |
| `src/layouts` | layout principal do painel |
| `src/contexts` | contextos de autenticação e carrinho |
| `src/services` | cliente HTTP (`api.js`), serviços de loja e autenticação, estado do carrinho e métricas |
| `src/styles` | CSS global, variáveis e estilos da loja |
| `test` | testes dos serviços e das rotas |

## Mais informações

Contratos da API, segurança e migração estão no [guia de integração](../docs/INTEGRACAO.md).