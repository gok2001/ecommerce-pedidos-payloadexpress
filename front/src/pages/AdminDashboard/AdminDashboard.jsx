import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, CreditCard, Package, ShoppingCart, TrendingUp, Users } from 'lucide-react'
import {
  Bar, CartesianGrid, Cell, ComposedChart, Legend, Line, Pie, PieChart, ResponsiveContainer,
  Tooltip, XAxis, YAxis
} from 'recharts'
import { produtosService, clientesService, pedidosService, pagamentosService } from '../../services/storeService'
import './AdminDashboard.css'

const money = value => Number(value || 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
const COLORS = ['#f5c518', '#28c987', '#f59e0b', '#ef5350', '#77818b']

function Stat({ icon: _Icon, label, value }) {
  return (
    <article className="admin-stat">
      <_Icon size={21} />
      <span>{label}</span>
      <strong>{value}</strong>
    </article>
  )
}

function monthKey(date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`
}

export default function AdminDashboard() {
  const [data, setData] = useState({ products: [], customers: [], orders: [], payments: [] })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([
      produtosService.listar(),
      clientesService.listar(),
      pedidosService.listar(),
      pagamentosService.listar()
    ])
      .then(([products, customers, orders, payments]) => {
        if (active) setData({ products, customers, orders, payments })
      })
      .catch(err => {
        if (active) setError(`Não foi possível carregar os indicadores: ${err.message}`)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  const confirmedOrders = data.orders.filter(order => ['PAGO', 'ENTREGUE'].includes(String(order.status || '').toUpperCase()))
  const revenue = confirmedOrders.reduce((sum, order) => sum + Number(order.total || 0), 0)

  const salesByMonth = useMemo(() => {
    const now = new Date()
    const months = Array.from({ length: 6 }, (_, index) => {
      const date = new Date(now.getFullYear(), now.getMonth() - 5 + index, 1)
      return {
        key: monthKey(date),
        month: date.toLocaleDateString('pt-BR', { month: 'short' }).replace('.', ''),
        sales: 0,
        orders: 0
      }
    })
    const lookup = new Map(months.map(item => [item.key, item]))
    data.orders.forEach(order => {
      const date = new Date(order.dataCriacao || order.data || order.createdAt)
      if (Number.isNaN(date.getTime())) return
      const bucket = lookup.get(monthKey(date))
      if (!bucket) return
      bucket.orders += 1
      if (['PAGO', 'ENTREGUE'].includes(String(order.status || '').toUpperCase())) {
        bucket.sales += Number(order.total || 0)
      }
    })
    return months
  }, [data.orders])

  const statusData = useMemo(() => {
    const labels = {
      ENTREGUE: 'Entregues',
      PAGO: 'Pagos',
      PROCESSANDO: 'Em processamento',
      EM_PROCESSAMENTO: 'Em processamento',
      PENDENTE: 'Pendentes',
      AGUARDANDO_PAGAMENTO: 'Aguardando pagamento',
      CANCELADO: 'Cancelados'
    }
    const grouped = new Map()
    data.orders.forEach(order => {
      const status = String(order.status || 'SEM_STATUS').toUpperCase()
      const name = labels[status] || status.replaceAll('_', ' ').toLowerCase().replace(/(^|\\s)\\S/g, char => char.toUpperCase())
      grouped.set(name, (grouped.get(name) || 0) + 1)
    })
    return [...grouped.entries()].map(([name, value]) => ({ name, value }))
  }, [data.orders])

  const paymentData = useMemo(() => {
    const totals = new Map()
    data.payments.forEach(payment => {
      const method = String(payment.metodo || payment.formaPagamento || 'OUTROS').toUpperCase()
      totals.set(method, (totals.get(method) || 0) + Number(payment.valor || 0))
    })
    const names = { CARTAO: 'Cartão', PIX: 'Pix', BOLETO: 'Boleto', TRANSFERENCIA: 'Transferência' }
    return [...totals.entries()].map(([method, value]) => ({
      method: names[method] || method,
      value
    })).sort((a, b) => b.value - a.value)
  }, [data.payments])

  const hasOrders = data.orders.length > 0
  const hasPayments = paymentData.length > 0

  return (
    <div className="admin-dashboard">
      <div className="admin-heading">
        <div>
          <span className="eyebrow">VISÃO GERAL</span>
          <h1>Dashboard</h1>
          <p>Acompanhe os principais indicadores da operação.</p>
        </div>
        <Link to="/loja" className="btn-outline">Visualizar loja <ArrowRight size={16} /></Link>
      </div>

      {error && <div className="alert error">{error}</div>}

      <section className="admin-stats" aria-label="Indicadores principais">
        <Stat icon={TrendingUp} label="Vendas confirmadas" value={money(revenue)} />
        <Stat icon={ShoppingCart} label="Pedidos" value={data.orders.length} />
        <Stat icon={Users} label="Clientes" value={data.customers.length} />
        <Stat icon={Package} label="Produtos" value={data.products.length} />
      </section>

      <section className="admin-charts-grid">
        <article className="admin-chart-panel admin-sales-chart">
          <div className="admin-chart-heading">
            <div><h2>Evolução das vendas</h2><p>Últimos seis meses</p></div>
            <span className="chart-unit">VALORES EM R$</span>
          </div>
          {loading ? <div className="chart-empty">Carregando dados...</div> : !hasOrders
            ? <div className="chart-empty">Ainda não há pedidos para apresentar.</div>
            : <div className="admin-chart-area">
                <ResponsiveContainer width="100%" height="100%">
                  <ComposedChart data={salesByMonth} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
                    <CartesianGrid stroke="rgba(255,255,255,.08)" vertical={false} />
                    <XAxis dataKey="month" tick={{ fill: '#aeb7c1', fontSize: 11 }} axisLine={false} tickLine={false} />
                    <YAxis yAxisId="sales" tick={{ fill: '#89939e', fontSize: 10 }} axisLine={false} tickLine={false} width={48} />
                    <YAxis yAxisId="orders" orientation="right" hide />
                    <Tooltip
                      cursor={{ fill: 'rgba(245,197,24,.07)' }}
                      contentStyle={{ background: '#14191e', border: '1px solid rgba(245,197,24,.35)', borderRadius: 9, color: '#fff' }}
                      formatter={(value, name) => [name === 'Vendas' ? money(value) : value, name]}
                    />
                    <Legend wrapperStyle={{ color: '#aeb7c1', fontSize: 11 }} />
                    <Bar yAxisId="sales" dataKey="sales" name="Vendas" fill="#f5c518" fillOpacity={0.68} radius={[5, 5, 0, 0]} maxBarSize={34} />
                    <Line yAxisId="orders" type="monotone" dataKey="orders" name="Pedidos" stroke="#d5dce3" strokeWidth={2} dot={{ r: 3, fill: '#d5dce3' }} />
                  </ComposedChart>
                </ResponsiveContainer>
              </div>
          }
        </article>

        <article className="admin-chart-panel">
          <div className="admin-chart-heading">
            <div><h2>Pedidos por situação</h2><p>Distribuição dos pedidos registrados</p></div>
          </div>
          {loading ? <div className="chart-empty">Carregando dados...</div> : statusData.length === 0
            ? <div className="chart-empty">Ainda não há pedidos para apresentar.</div>
            : <div className="admin-status-chart">
                <div className="admin-donut-wrap">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie data={statusData} dataKey="value" nameKey="name" innerRadius="65%" outerRadius="92%" paddingAngle={3} stroke="none">
                        {statusData.map((entry, index) => <Cell key={entry.name} fill={COLORS[index % COLORS.length]} />)}
                      </Pie>
                      <Tooltip contentStyle={{ background: '#14191e', border: '1px solid rgba(245,197,24,.35)', borderRadius: 9, color: '#fff' }} />
                    </PieChart>
                  </ResponsiveContainer>
                  <div className="admin-donut-total"><strong>{data.orders.length}</strong><span>Pedidos</span></div>
                </div>
                <ul className="admin-chart-legend">
                  {statusData.map((item, index) => (
                    <li key={item.name}><i style={{ background: COLORS[index % COLORS.length] }} /><span>{item.name}</span><b>{item.value}</b></li>
                  ))}
                </ul>
              </div>
          }
        </article>

        <article className="admin-chart-panel admin-payment-chart">
          <div className="admin-chart-heading">
            <div><h2>Volume por pagamento</h2><p>Valores registrados por método</p></div>
            <CreditCard size={19} />
          </div>
          {loading ? <div className="chart-empty">Carregando dados...</div> : !hasPayments
            ? <div className="chart-empty">Ainda não há pagamentos para apresentar.</div>
            : <div className="admin-payment-list">
                {paymentData.map((item, index) => {
                  const total = paymentData.reduce((sum, payment) => sum + payment.value, 0)
                  const percent = total ? (item.value / total) * 100 : 0
                  return <div className="admin-payment-row" key={item.method}>
                    <div className="admin-payment-label"><span>{item.method}</span><b>{money(item.value)}</b></div>
                    <div className="admin-payment-track"><i style={{ width: `${percent}%`, background: COLORS[index % COLORS.length] }} /></div>
                  </div>
                })}
              </div>
          }
        </article>
      </section>
      <p className="admin-dashboard-note">Os gráficos são calculados com os registros retornados pela API configurada.</p>
    </div>
  )
}
