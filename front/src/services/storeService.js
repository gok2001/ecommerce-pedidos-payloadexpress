import { api, endpoints } from './api.js'
const resource = (path, id) => `${path}/${encodeURIComponent(id)}`
export async function listarTodas(path, get = api.get) {
  const all = []
  let page = 0
  while (true) {
    const value = await get(`${path}${path.includes('?') ? '&' : '?'}page=${page}&size=100`)
    if (Array.isArray(value)) return value
    const content = value?.content || value?.data
    if (!Array.isArray(content)) throw new Error('Formato de listagem inválido retornado pela API.')
    all.push(...content)
    if (value.last === true || !value.totalPages || page + 1 >= value.totalPages) return all
    page += 1
  }
}
export const produtosService = {
  listar: (params = {}) => listarTodas(`${endpoints.produtos}${Object.keys(params).length ? `?${new URLSearchParams(params)}` : ''}`),
  buscar: id => api.get(resource(endpoints.produtos, id)),
  criar: data => api.post(endpoints.produtos, data),
  atualizar: (id, data) => api.put(resource(endpoints.produtos, id), data),
  excluir: id => api.delete(resource(endpoints.produtos, id))
}
export const categoriasService = { listar: () => api.get(endpoints.categorias) }
export const clientesService = {
  listar: () => listarTodas(endpoints.clientes),
  criar: data => api.post(endpoints.clientes, data),
  atualizar: (id, data) => api.put(resource(endpoints.clientes, id), data),
  excluir: id => api.delete(resource(endpoints.clientes, id))
}
export const pedidosService = {
  listar: () => listarTodas(endpoints.pedidos),
  meus: () => listarTodas(`${endpoints.pedidos}/meus`),
  criar: (data, chave) => api.post(endpoints.pedidos, data, { 'Idempotency-Key': chave }),
  atualizar: (id, data) => api.patch(resource(endpoints.pedidos, id), data)
}
export const pagamentosService = { listar: () => listarTodas(endpoints.pagamentos) }
