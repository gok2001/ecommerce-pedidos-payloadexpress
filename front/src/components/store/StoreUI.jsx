import { useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import {
  ShoppingCart, Package, UserRound, LogOut, LayoutDashboard, Menu,
  PanelLeftClose, PanelLeftOpen, ClipboardList, CreditCard, Users,
  Store, X
} from 'lucide-react'
import { useCart } from '../../contexts/CartContext'
import { useAuth } from '../../contexts/AuthContext'

function Brand({ collapsed = false }) {
  return (
    <Link to="/loja" className={`px-brand ${collapsed ? 'is-compact' : ''}`} aria-label="Payload Express - início">
      <img src="/images/px-logo-metallic.png" alt="Símbolo PX" />
      {!collapsed && <span className="px-brand-copy"><strong>PAYLOAD <em>EXPRESS</em></strong><small>TECNOLOGIA E ACESSÓRIOS</small></span>}
    </Link>
  )
}

function SidebarFrame({ title, children, footer, compactDefault = false }) {
  const [collapsed, setCollapsed] = useState(compactDefault)
  const [mobileOpen, setMobileOpen] = useState(false)
  return (
    <>
      <button className="px-mobile-trigger" onClick={() => setMobileOpen(true)} aria-label="Abrir menu">
        <Menu size={21} />
      </button>
      {mobileOpen && <button className="px-sidebar-scrim" aria-label="Fechar menu" onClick={() => setMobileOpen(false)} />}
      <aside className={`px-sidebar ${collapsed ? 'is-collapsed' : ''} ${mobileOpen ? 'is-mobile-open' : ''}`}>
        <div className="px-sidebar-top">
          <Brand collapsed={collapsed} />
          <button className="px-collapse-toggle" onClick={() => setCollapsed(value => !value)} aria-label={collapsed ? 'Expandir menu' : 'Recolher menu'} title={collapsed ? 'Expandir menu' : 'Recolher menu'}>
            {collapsed ? <PanelLeftOpen size={18} /> : <PanelLeftClose size={18} />}
          </button>
          <button className="px-mobile-close" onClick={() => setMobileOpen(false)} aria-label="Fechar menu"><X size={20}/></button>
        </div>
        <div className="px-sidebar-caption">{title}</div>
        <nav className="px-sidebar-nav" onClick={() => setMobileOpen(false)}>{children}</nav>
        <div className="px-sidebar-footer">{footer}</div>
      </aside>
    </>
  )
}

function SidebarLink({ to, icon: Icon, children, end = false, badge, onClick, plain = false }) {
  const content = <><Icon size={19} strokeWidth={1.8} /><span>{children}</span>{badge > 0 && <b className="px-nav-badge">{badge}</b>}</>
  return plain ? <Link to={to} onClick={onClick} className="px-sidebar-link" title={children}>{content}</Link> : (
    <NavLink to={to} end={end} onClick={onClick} className={({ isActive }) => `px-sidebar-link ${isActive ? 'active' : ''}`} title={children}>{content}</NavLink>
  )
}

export function StoreHeader() {
  const { count } = useCart()
  const { user, logout, error } = useAuth()
  return (
    <SidebarFrame title="ÁREA DO CLIENTE" footer={
      <>
        {error && <div className="alert error" role="alert">{error}</div>}
        {user?.role === 'ADMIN' && <Link to="/admin" className="px-sidebar-link"><LayoutDashboard size={19}/><span>Painel administrativo</span></Link>}
        {user && <div className="px-user-chip"><span className="px-avatar">{(user.nome || 'C').slice(0,1).toUpperCase()}</span><span className="px-user-copy"><b>{user.nome || 'Cliente'}</b><small>{user.role === 'ADMIN' ? 'Administrador' : 'Minha conta'}</small></span></div>}
        {user ? <button className="px-sidebar-link px-logout" onClick={logout}><LogOut size={19}/><span>Sair</span></button> : <Link className="px-sidebar-link" to="/login"><UserRound size={19}/><span>Entrar</span></Link>}
      </>
    }>
      <SidebarLink to="/loja" end icon={Store}>Início</SidebarLink>
      <SidebarLink to="/carrinho" icon={ShoppingCart} badge={count}>Carrinho</SidebarLink>
      {user && <SidebarLink to="/meus-pedidos" icon={ClipboardList}>Meus pedidos</SidebarLink>}
      {user && <SidebarLink to="/minha-conta" icon={UserRound}>Minha conta</SidebarLink>}
    </SidebarFrame>
  )
}

export function StoreFooter() {
  return <footer className="store-footer"><b>PAYLOAD EXPRESS</b><span>Uma experiência de compra simples, segura e rápida.</span><small>Projeto acadêmico — pagamentos demonstrativos.</small></footer>
}

export function AdminNav() {
  const { user, logout, error } = useAuth()
  return (
    <SidebarFrame title="PAINEL ADMINISTRATIVO" footer={
      <>
        {error && <div className="alert error" role="alert">{error}</div>}
        <div className="px-user-chip"><span className="px-avatar">{(user?.nome || 'A').slice(0,1).toUpperCase()}</span><span className="px-user-copy"><b>{user?.nome || 'Administrador'}</b><small>Administrador</small></span></div>
        <Link to="/loja" className="px-sidebar-link"><Store size={19}/><span>Visualizar loja</span></Link>
        <button className="px-sidebar-link px-logout" onClick={logout}><LogOut size={19}/><span>Sair</span></button>
      </>
    }>
      <SidebarLink to="/admin" end icon={LayoutDashboard}>Dashboard</SidebarLink>
      <SidebarLink to="/admin/produtos" icon={Package}>Produtos</SidebarLink>
      <SidebarLink to="/admin/clientes" icon={Users}>Clientes</SidebarLink>
      <SidebarLink to="/admin/pedidos" icon={ShoppingCart}>Pedidos</SidebarLink>
      <SidebarLink to="/admin/pagamentos" icon={CreditCard}>Pagamentos</SidebarLink>
    </SidebarFrame>
  )
}

export function ProductCard({ product, onAdd }) {
  const name = product.nome || product.name
  const productPrice = Number(product.preco ?? product.price ?? 0)
  return (
    <article className="product-card">
      <Link to={`/produto/${encodeURIComponent(product.id)}`} className="product-image">
        <img src={product.imagem || product.image || 'https://placehold.co/600x420/171b20/d6a928?text=Payload+Express'} alt={name}/>
        <span>{product.categoria || product.category || 'Tecnologia'}</span>
      </Link>
      <div className="product-info">
        <small>{product.codigo || 'PAYLOAD'}</small>
        <Link to={`/produto/${encodeURIComponent(product.id)}`}><h3>{name}</h3></Link>
        <p>{product.descricao || product.description || 'Produto selecionado Payload Express.'}</p>
        <div className="product-buy"><strong>{productPrice.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</strong><button disabled={product.ativo === false || Number(product.quantidadeEmEstoque) <= 0} onClick={() => onAdd(product)} aria-label={`Adicionar ${name} ao carrinho`} title="Adicionar ao carrinho"><ShoppingCart size={21} strokeWidth={2.2}/></button></div>
      </div>
    </article>
  )
}
