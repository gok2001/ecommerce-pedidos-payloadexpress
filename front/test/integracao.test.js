import { test, beforeEach } from 'node:test'
import assert from 'node:assert/strict'
import { listarTodas, pedidosService } from '../src/services/storeService.js'
import { pedidoConfirmado, totaisPorMetodo } from '../src/services/metrics.js'
import { api, resetCsrf, ApiError } from '../src/services/api.js'
import { authService } from '../src/services/authService.js'
const calls = []
const events = []
let responses
beforeEach(() => {
  resetCsrf(); calls.length = 0; events.length = 0; responses = []
  globalThis.window = { dispatchEvent: e => events.push(e.type) }
  globalThis.fetch = async (url, options) => {
    calls.push({ url, ...options })
    if (url.endsWith('/auth/csrf')) return { ok: true, status: 200, json: async () => ({ token: 'csrf-real', headerName: 'X-CSRF-TOKEN' }) }
    return responses.shift() || { ok: true, status: 200, json: async () => ({}) }
  }
})
test('carrega todas as páginas, preserva filtros e aceita arrays', async () => {
  const paths = []
  const result = await listarTodas('/produtos?ativo=true', async path => {
    paths.push(path)
    return paths.length === 1 ? { content: Array.from({ length: 20 }, (_, id) => ({ id })), totalPages: 2 } : { content: [{ id: 20 }], totalPages: 2, last: true }
  })
  assert.equal(result.length, 21)
  assert.match(paths[1], /ativo=true&page=1/)
  assert.deepEqual(await listarTodas('/x', async () => [1, 2]), [1, 2])
  await assert.rejects(listarTodas('/x', async () => ({})), /Formato/)
})
test('checkout faz uma escrita com cookie, CSRF e idempotência', async () => {
  await pedidosService.criar({ endereco: 'Rua A', formaPagamento: 'PIX', itens: [{ produtoId: 'P1', quantidade: 2 }] }, 'uuid')
  assert.equal(calls.length, 2)
  assert.ok(calls[1].url.endsWith('/api/v1/pedidos'))
  assert.equal(calls[1].method, 'POST')
  assert.equal(calls[1].credentials, 'include')
  assert.equal(calls[1].headers['X-CSRF-TOKEN'], 'csrf-real')
  assert.equal(calls[1].headers['Idempotency-Key'], 'uuid')
  assert.equal(calls[1].headers.Authorization, undefined)
})
test('meus pedidos usa rota do proprietário e não lista administrativa', async () => {
  responses.push({ ok: true, status: 200, json: async () => ({ content: [], totalPages: 0 }) })
  await pedidosService.meus()
  assert.match(calls[0].url, /pedidos\/meus\?/)
})
test('401 sinaliza sessão expirada; 403 conserva mensagem e status', async () => {
  responses.push({ ok: false, status: 401, json: async () => ({ message: 'Sessão expirada' }) })
  await assert.rejects(api.get('/pedidos/meus'), e => e instanceof ApiError && e.status === 401)
  assert.deepEqual(events, ['payload:unauthorized'])
  responses.push({ ok: false, status: 403, json: async () => ({ message: 'Sem permissão' }) })
  await assert.rejects(api.get('/clientes'), { message: 'Sem permissão', status: 403 })
})
test('logout aceita 204 e login renova o token CSRF', async () => {
  await authService.login('a@b.com', 'senha')
  responses.push({ ok: true, status: 204 })
  await authService.logout()
  assert.equal(calls.filter(c => c.url.endsWith('/auth/csrf')).length, 2)
})
test('rede indisponível e erros sem JSON viram mensagens úteis', async () => {
  responses.push({ ok: false, status: 500, json: async () => { throw Error('html') } })
  await assert.rejects(api.get('/x'), { status: 500 })
  globalThis.fetch = async () => { throw new TypeError('offline') }
  await assert.rejects(api.get('/x'), { status: 0 })
})
test('receita inclui enviados e entregues sem contar pendentes/cancelados', () => {
  const orders = ['PENDENTE', 'PROCESSANDO', 'ENVIADO', 'ENTREGUE', 'CANCELADO'].map(status => ({ status, total: 10 }))
  assert.equal(orders.filter(pedidoConfirmado).reduce((sum, o) => sum + o.total, 0), 30)
  const totals = totaisPorMetodo([{ metodo: 'PIX', status: 'APROVADO', valor: 10 }, { metodo: 'BOLETO', status: 'PENDENTE', valor: 50 }, { metodo: 'PIX', status: 'CANCELADO', valor: 20 }])
  assert.deepEqual([...totals], [['PIX', 10]])
})

test('carrinho restaura itens válidos, recupera JSON corrompido e limita quantidades', async () => {
  const { readCart, addItem, updateItem } = await import('../src/services/cartState.js')
  const product = { id: 'P1', nome: 'Produto', preco: 25, quantidadeEmEstoque: 2, ativo: true }
  assert.deepEqual(readCart('{invalid'), [])
  assert.deepEqual(readCart('{}'), [])
  assert.deepEqual(readCart('[null,{},false]'), [])
  let items = addItem([], product)
  assert.equal(readCart(JSON.stringify(items))[0].quantity, 1)
  items = addItem(items, product)
  items = addItem(items, product)
  assert.equal(items[0].quantity, 2)
  assert.equal(updateItem(items, 'P1', 1.8)[0].quantity, 1)
  assert.equal(updateItem(items, 'P1', 99)[0].quantity, 2)
  assert.deepEqual(addItem([], { ...product, quantidadeEmEstoque: 0 }), [])
  assert.deepEqual(addItem([], { ...product, ativo: false }), [])
})
test('edição de produto envia versão e preserva erro de conflito', async () => {
  const { produtosService } = await import('../src/services/storeService.js')
  responses.push({ ok: false, status: 409, json: async () => ({ message: 'Produto alterado por outra operação.' }) })
  await assert.rejects(produtosService.atualizar('P1', { codigo: 'P1', versao: 2 }), { status: 409 })
  assert.equal(JSON.parse(calls[1].body).versao, 2)
})
test('403 descarta CSRF antigo antes da próxima escrita', async () => {
  responses.push({ ok: false, status: 403, json: async () => ({ message: 'Token CSRF inválido' }) })
  await assert.rejects(api.post('/x', {}), { status: 403 })
  await api.post('/x', {})
  assert.equal(calls.filter(c => c.url.endsWith('/auth/csrf')).length, 2)
})
test('rotas React de login, cadastro e carrinho renderizam com os contratos atuais', async () => {
  const browserWindow = globalThis.window
  delete globalThis.window
  const { createServer } = await import('vite')
  const { createElement } = await import('react')
  const { renderToString } = await import('react-dom/server')
  const { MemoryRouter } = await import('react-router-dom')
  const { fileURLToPath } = await import('node:url')
  const stored = new Map()
  globalThis.localStorage = { getItem: key => stored.get(key) ?? null, setItem: (key, value) => stored.set(key, value), removeItem: key => stored.delete(key) }
  const server = await createServer({ root: fileURLToPath(new URL('..', import.meta.url)), server: { middlewareMode: true, hmr: false }, appType: 'custom', logLevel: 'error' })
  try {
    const { default: App } = await server.ssrLoadModule('/src/App.jsx')
    const render = path => renderToString(createElement(MemoryRouter, { initialEntries: [path] }, createElement(App)))
    assert.match(render('/login'), /current-password/)
    const cadastro = render('/cadastro')
    assert.match(cadastro, /name="senha"/)
    assert.match(cadastro, /name="confirmacao"/)
    stored.set('payload_cart', JSON.stringify([{ id: 'P1', nome: 'Produto preservado', preco: 25, quantidadeEmEstoque: 2, quantity: 1 }]))
    assert.match(render('/carrinho'), /Produto preservado/)
    assert.match(render('/carrinho'), /checkout/)
  } finally { await server.close(); globalThis.window = browserWindow }
})
