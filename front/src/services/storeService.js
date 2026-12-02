import { api, endpoints, IS_SPRING_API } from './api'

const unwrap = value => Array.isArray(value) ? value : value?.content || value?.data || []
const cleanCpf = value => String(value || '').replace(/\D/g, '')
const paymentKey = 'payload_payment_methods'

function readPaymentMethods() {
  try { return JSON.parse(localStorage.getItem(paymentKey) || '{}') } catch { return {} }
}
function methodFromOrder(order) {
  const saved = readPaymentMethods()[order.numero]
  if (saved) return saved
  return order.tipoPagamento || (order.comprovante ? String(order.comprovante).split('-')[0] : '')
}
function normalizePayment(value) {
  const status = String(value || '').toUpperCase()
  return status === 'PAGO' ? 'APROVADO' : status === 'REPROVADO' ? 'REPROVADO' : 'PENDENTE'
}
function normalizeOrderStatus(value) {
  const status = String(value || '').toUpperCase()
  return status === 'PROCESSANDO' ? 'PAGO' : status
}
function mapProduto(row) {
  return {
    ...row,
    id: row.codigo,
    codigo: row.codigo,
    nome: row.nome,
    descricao: row.descricao,
    preco: Number(row.preco || 0),
    quantidadeEmEstoque: Number(row.quantidadeEmEstoque || 0),
    categoria: row.categoria || 'Outros',
    imagem: row.imagemUrl || row.imagem || '',
    ativo: row.ativo !== false
  }
}
function produtoRequest(data) {
  return {
    codigo: String(data.codigo || data.id || '').trim(),
    nome: data.nome,
    descricao: data.descricao || 'Sem descrição informada',
    preco: Number(data.preco),
    quantidadeEmEstoque: Number(data.quantidadeEmEstoque),
    categoria: data.categoria || 'Outros',
    imagemUrl: data.imagemUrl || data.imagem || ''
  }
}
function mapCliente(row) {
  return {
    ...row,
    id: row.documento,
    cpf: row.documento,
    documento: row.documento,
    ativo: row.ativo !== false
  }
}
function clienteRequest(data, documento) {
  return {
    nome: data.nome,
    documento: cleanCpf(data.documento || data.cpf || documento),
    email: data.email,
    telefone: String(data.telefone || '').replace(/\D/g, ''),
    endereco: data.endereco || 'Endereço não informado'
  }
}
function mapPedido(row, clientes = []) {
  const cliente = clientes.find(item => cleanCpf(item.documento || item.cpf) === cleanCpf(row.documentoCliente))
  const itens = (row.itens || []).map(item => ({
    produtoId: item.codigoProduto,
    codigoProduto: item.codigoProduto,
    nome: item.nomeProduto,
    quantidade: Number(item.quantidade || 0),
    precoUnitario: Number(item.precoPraticado || 0),
    subtotal: Number(item.subtotal || 0)
  }))
  return {
    id: row.numero,
    numero: row.numero,
    clienteId: row.documentoCliente,
    clienteCpf: row.documentoCliente,
    clienteNome: cliente?.nome || 'Cliente',
    clienteEmail: cliente?.email || '',
    data: row.data,
    dataCriacao: row.data ? `${row.data}T12:00:00` : null,
    total: Number(row.valorTotal || 0),
    subtotal: Number(row.valorTotal || 0),
    status: normalizeOrderStatus(row.situacao),
    situacaoPagamento: row.pagamento,
    pagamento: normalizePayment(row.pagamento),
    formaPagamento: methodFromOrder(row),
    comprovante: row.comprovante || '',
    endereco: row.enderecoEntrega || cliente?.endereco || '',
    itens
  }
}

export const produtosService = {
  listar: async () => {
    const result = await api.get(`${endpoints.produtos}?page=0&size=500`)
    return unwrap(result).map(IS_SPRING_API ? mapProduto : item => item)
  },
  buscar: async id => {
    const result = await api.get(`${endpoints.produtos}/${encodeURIComponent(id)}`)
    return IS_SPRING_API ? mapProduto(result) : result
  },
  criar: async data => {
    const result = await api.post(endpoints.produtos, IS_SPRING_API ? produtoRequest(data) : data)
    return IS_SPRING_API ? mapProduto(result) : result
  },
  atualizar: async (id, data) => {
    const result = await api.put(`${endpoints.produtos}/${encodeURIComponent(id)}`, IS_SPRING_API ? produtoRequest({ ...data, codigo: data.codigo || id }) : data)
    return IS_SPRING_API ? mapProduto(result) : result
  },
  excluir: id => api.delete(`${endpoints.produtos}/${encodeURIComponent(id)}`)
}

export const clientesService = {
  listar: async () => {
    const result = await api.get(`${endpoints.clientes}?page=0&size=500`)
    return unwrap(result).map(IS_SPRING_API ? mapCliente : item => item)
  },
  buscar: async id => {
    const result = await api.get(`${endpoints.clientes}/${encodeURIComponent(IS_SPRING_API ? cleanCpf(id) : id)}`)
    return IS_SPRING_API ? mapCliente(result) : result
  },
  me: async () => mapCliente(await api.get(`${endpoints.clientes}/me`)),
  atualizarMeu: async data => mapCliente(await api.put(`${endpoints.clientes}/me`, IS_SPRING_API ? clienteRequest(data, data.cpf) : data)),
  criar: async data => {
    const result = await api.post(endpoints.clientes, IS_SPRING_API ? clienteRequest(data) : data)
    return IS_SPRING_API ? mapCliente(result) : result
  },
  atualizar: async (id, data) => {
    if (!IS_SPRING_API) return api.put(`${endpoints.clientes}/${id}`, data)
    const current = data.endereco ? data : await clientesService.buscar(id)
    const result = await api.put(`${endpoints.clientes}/${encodeURIComponent(cleanCpf(id))}`, clienteRequest({ ...current, ...data }, id))
    return mapCliente(result)
  },
  excluir: id => api.delete(`${endpoints.clientes}/${encodeURIComponent(IS_SPRING_API ? cleanCpf(id) : id)}`)
}

export const pedidosService = {
  listar: async () => {
    const result = await api.get(`${endpoints.pedidos}?page=0&size=500&sort=data,desc`)
    const rows = unwrap(result)
    if (!IS_SPRING_API) return rows
    const clientes = await clientesService.listar()
    return rows.map(row => mapPedido(row, clientes))
  },
  meus: async () => {
    if (!IS_SPRING_API) return unwrap(await api.get(endpoints.pedidos))
    const result = await api.get(`${endpoints.pedidos}/meus?page=0&size=500&sort=data,desc`)
    const session = (() => { try { return JSON.parse(localStorage.getItem('payload_user') || 'null') } catch { return null } })()
    const cliente = session ? [{ documento: session.documento || session.cpf, nome: session.nome || session.name, email: session.email }] : []
    return unwrap(result).map(row => mapPedido(row, cliente))
  },
  buscar: async id => {
    const result = await api.get(`${endpoints.pedidos}/${encodeURIComponent(id)}`)
    if (!IS_SPRING_API) return result
    const clientes = await clientesService.listar()
    return mapPedido(result, clientes)
  },
  criar: async data => {
    if (!IS_SPRING_API) return api.post(endpoints.pedidos, data)

    const documento = cleanCpf(data.documentoCliente || data.clienteCpf || data.cpf)
    if (documento.length !== 11) throw new Error('O cadastro do cliente precisa ter um CPF válido para criar o pedido.')

    const numero = `PE-${Date.now()}-${Math.random().toString(36).slice(2, 7).toUpperCase()}`
    const now = new Date()
    const localDate = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
    const method = String(data.formaPagamento || 'PIX').toUpperCase()
    await api.post(endpoints.pedidos, {
      numero,
      documentoCliente: documento,
      data: localDate,
      enderecoEntrega: data.endereco,
      itens: (data.itens || []).map(item => ({
        codigoProduto: String(item.codigoProduto || item.produtoId || item.id),
        quantidade: Number(item.quantidade)
      }))
    })

    // A confirmação é acadêmica: o Back-End registra a tentativa, mas não se conecta a bancos.
    const finalOrder = await api.post(`${endpoints.pedidos}/${encodeURIComponent(numero)}/pagamento`, {
      tipo: method,
      aprovado: method !== 'BOLETO'
    })
    return mapPedido(finalOrder)
  },
  atualizar: async (id, data) => {
    if (!IS_SPRING_API) return api.patch(`${endpoints.pedidos}/${id}`, data)
    const status = String(data.status || data.situacao || '').toUpperCase()
    if (status === 'PAGO') {
      const current = await api.get(`${endpoints.pedidos}/${encodeURIComponent(id)}`)
      const method = current.tipoPagamento || readPaymentMethods()[id] || 'PIX'
      const result = await api.post(`${endpoints.pedidos}/${encodeURIComponent(id)}/pagamento`, { tipo: method, aprovado: true })
      return mapPedido(result)
    }
    const result = await api.patch(`${endpoints.pedidos}/${encodeURIComponent(id)}/status`, { situacao: status })
    return mapPedido(result)
  }
}

export const pagamentosService = {
  listar: async () => {
    if (!IS_SPRING_API) return unwrap(await api.get(endpoints.pagamentos))
    const rows = unwrap(await api.get(`${endpoints.pagamentos}?page=0&size=500&sort=dataHora,desc`))
    return rows.map(row => ({
      id: row.id,
      pedidoId: row.pedidoNumero,
      metodo: row.tipo,
      valor: Number(row.valor || 0),
      status: row.situacao,
      comprovante: row.comprovante || '',
      data: row.dataHora
    }))
  },
  criar: data => api.post(endpoints.pagamentos, data)
}
