# Payload Express — Front-End

Aplicação React + Vite com duas experiências: loja virtual para clientes e painel administrativo. A persistência atual utiliza JSON Server. A camada de serviços está isolada para facilitar a futura integração com Spring Boot.

## Requisitos
- Node.js 20 ou superior
- NPM

## Executar
Abra dois terminais na raiz do repositório.

Terminal 1 — API simulada:
```bash
cd mock-api
npm install
npm start
```
A API ficará disponível em `http://localhost:3000`.

Terminal 2 — Front-End:
```bash
cd front
npm install
cp .env.example .env
npm run dev
```
No Windows CMD, copie `.env.example` para `.env` manualmente.

## Contas de demonstração
- Administrador: `admin@payloadexpress.com` / `admin123`
- Cliente: `cliente@payloadexpress.com` / `123456`

**Segurança:** o login atual é somente uma simulação de interface. Não utilize essas credenciais em produção. O JSON Server não autentica nem autoriza usuários. A autenticação definitiva deverá ser implementada no Spring Boot com Spring Security, BCrypt e JWT. O formulário de cadastro persiste o cadastro básico do cliente, mas não cria uma credencial segura.

## Funcionalidades disponíveis
- Catálogo com busca, categoria e preço máximo.
- Detalhes de produto e estoque.
- Carrinho persistido no `localStorage`.
- Checkout demonstrativo com Pix, cartão e boleto.
- Registro de pedido e pagamento simulado no JSON Server.
- Atualização demonstrativa do estoque após compra.
- Área do cliente com pedidos.
- Painel ADM com dashboard, CRUD de produtos, cadastro/edição de clientes, gestão de pedidos e consulta de pagamentos.
- Rotas protegidas por perfil apenas no modo de demonstração.

## Integração futura com Spring Boot
A comunicação HTTP fica em `src/services/api.js` e os recursos em `src/services/storeService.js`. Para apontar para Spring Boot, configure:
```env
VITE_API_URL=http://localhost:8080
VITE_API_MODE=spring
```
O modo Spring acrescenta o prefixo `/api` aos recursos. Os contratos e formatos deverão ser alinhados com o Back-End; páginas e componentes não devem realizar `fetch` diretamente.

## Estrutura
```text
src/
  components/store/  # Cabeçalho, navegação, cards e UI compartilhada
  contexts/          # Carrinho e sessão de demonstração
  pages/             # Rotas e telas
  services/          # Cliente HTTP e serviços de domínio
  styles/            # Estilos globais e responsivos
mock-api/
  db.json            # Base local do JSON Server
```

## Scripts
- `npm run dev`: desenvolvimento
- `npm run build`: build de produção
- `npm run preview`: pré-visualização do build
- `npm run lint`: ESLint

## Limitações conhecidas da demonstração
- Login e perfis não são seguros; são somente demonstrativos.
- Pagamentos não se conectam a instituições financeiras.
- Frete não é calculado; aparece como etapa a calcular.
- A baixa de estoque é executada no cliente para demonstração. Na API definitiva deverá ser transacional no servidor para evitar concorrência e vendas acima do estoque.
- A aplicação não substitui validações de negócio do Back-End.
