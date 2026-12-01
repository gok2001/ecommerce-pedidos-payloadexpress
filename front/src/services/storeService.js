import { api, endpoints } from './api'
const unwrap = value => Array.isArray(value) ? value : value?.content || value?.data || []
export const produtosService = {
  listar: async () => unwrap(await api.get(endpoints.produtos)),
  buscar: id => api.get(`${endpoints.produtos}/${id}`),
  criar: data => api.post(endpoints.produtos, data),
  atualizar: (id, data) => api.put(`${endpoints.produtos}/${id}`, data),
  excluir: id => api.delete(`${endpoints.produtos}/${id}`)
}
export const clientesService = {
  listar: async () => unwrap(await api.get(endpoints.clientes)),
  criar: data => api.post(endpoints.clientes, data),
  atualizar: (id, data) => api.put(`${endpoints.clientes}/${id}`, data),
  excluir: id => api.delete(`${endpoints.clientes}/${id}`)
}
export const pedidosService = {
  listar: async () => unwrap(await api.get(endpoints.pedidos)),
  criar: data => api.post(endpoints.pedidos, data),
  atualizar: (id, data) => api.patch(`${endpoints.pedidos}/${id}`, data)
}
export const pagamentosService = {
  listar: async () => unwrap(await api.get(endpoints.pagamentos)),
  criar: data => api.post(endpoints.pagamentos, data)
}
