export const pedidoConfirmado = order => ['PROCESSANDO', 'ENVIADO', 'ENTREGUE'].includes(order.status)
export function totaisPorMetodo(payments) {
  const totals = new Map()
  payments.filter(p => p.status === 'APROVADO').forEach(p => totals.set(p.metodo, (totals.get(p.metodo) || 0) + Number(p.valor)))
  return totals
}
