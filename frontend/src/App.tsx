import { useEffect, useMemo, useRef, useState } from 'react'
import { Activity, ArrowRight, ArrowUpRight, Boxes, Building2, CircleHelp, Clock3, LayoutDashboard, LogOut, Menu, Package, Plus, Search, Settings2, ShieldCheck, Truck, Users, X } from 'lucide-react'
import { clearToken, login, register, roleName, savedToken, saveToken, servicePageSize, shipmentsApi, usersApi, warehousesApi } from './api'
import type { PageResponse, ShipmentSummary, WarehouseUtilization } from './api'
import type { Page, Role, Shipment, ShipmentStatus, User, Warehouse } from './types'

const nav: { name: Page; icon: typeof LayoutDashboard; adminOnly?: boolean; warehousePartnerOrAdmin?: boolean }[] = [
  { name: 'Overview', icon: LayoutDashboard }, { name: 'Shipments', icon: Package },
  { name: 'Warehouses', icon: Building2, warehousePartnerOrAdmin: true }, { name: 'Users', icon: Users, adminOnly: true },
]
const displayDate = (value?: string) => value ? new Date(value).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' }) : '—'
const titleCase = (value?: string) => (value || 'Unknown').toLowerCase().replaceAll('_', ' ').replace(/\b\w/g, x => x.toUpperCase())
const shipmentStatuses: ShipmentStatus[] = ['CREATED', 'PICKUP_SCHEDULED', 'PICKED_UP', 'AT_WAREHOUSE', 'DISPATCHED', 'IN_TRANSIT', 'OUT_FOR_DELIVERY', 'DELIVERED', 'DELIVERY_FAILED', 'CANCELLED', 'RETURNED']
export default function App() {
  const [user, setUser] = useState<User | null>(() => {
    try { return JSON.parse(localStorage.getItem('northstar-user') || 'null') } catch { return null }
  })
  const [page, setPage] = useState<Page>('Overview')
  const [drawer, setDrawer] = useState(false)
  const [menuOpen, setMenuOpen] = useState(false)
  const [shipments, setShipments] = useState<Shipment[]>([])
  const [warehouses, setWarehouses] = useState<Warehouse[]>([])
  const [users, setUsers] = useState<User[]>([])
  const [shipmentPage, setShipmentPage] = useState<PageResponse<Shipment> | null>(null)
  const [warehousePage, setWarehousePage] = useState<PageResponse<Warehouse> | null>(null)
  const [userPage, setUserPage] = useState<PageResponse<User> | null>(null)
  const [userTotalCount, setUserTotalCount] = useState(0)
  const [shipmentPageNumber, setShipmentPageNumber] = useState(0)
  const [warehousePageNumber, setWarehousePageNumber] = useState(0)
  const [userPageNumber, setUserPageNumber] = useState(0)
  const [shipmentSummary, setShipmentSummary] = useState<ShipmentSummary | null>(null)
  const [warehouseUtilization, setWarehouseUtilization] = useState<WarehouseUtilization | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [shipmentStatusFilter, setShipmentStatusFilter] = useState('')
  const [shipmentSortBy, setShipmentSortBy] = useState('createdAt')
  const [shipmentSortOrder, setShipmentSortOrder] = useState<'ASC' | 'DESC'>('DESC')
  const [warehouseStatusFilter, setWarehouseStatusFilter] = useState('')
  const [warehouseSortBy, setWarehouseSortBy] = useState('name')
  const [warehouseSortOrder, setWarehouseSortOrder] = useState<'ASC' | 'DESC'>('ASC')
  const [userRoleFilter, setUserRoleFilter] = useState<Role | ''>('')
  const [userSortBy, setUserSortBy] = useState('fullName')
  const [userSortOrder, setUserSortOrder] = useState<'ASC' | 'DESC'>('ASC')
  const [modal, setModal] = useState<{ kind: string; item?: unknown } | null>(null)
  const [toast, setToast] = useState('')
  const csvInput = useRef<HTMLInputElement>(null)

  const refresh = async () => {
    if (!user) return
    setLoading(true); setError('')
    const shipmentFilters = { status: shipmentStatusFilter || undefined, sortBy: shipmentSortBy, sortOrder: shipmentSortOrder }
    const shipmentRequest = user.role === 'ADMIN'
      ? shipmentsApi.page(shipmentPageNumber, servicePageSize, shipmentFilters).then(result => { setShipmentPage(result); setShipments(result.content) })
      : Promise.all([
          shipmentsApi.all(shipmentFilters),
          user.role === 'WAREHOUSE_PARTNER' ? warehousesApi.byManager(user.id) : Promise.resolve([] as Warehouse[]),
        ]).then(([allShipments, managedWarehouses]) => {
          const visible = user.role === 'CUSTOMER'
            ? allShipments.filter(shipment => shipment.userId === user.id)
            : allShipments.filter(shipment => managedWarehouses.some(warehouse => warehouse.id === shipment.originWarehouseId))
          const start = shipmentPageNumber * servicePageSize
          const pageContent = visible.slice(start, start + servicePageSize)
          const totalPages = Math.ceil(visible.length / servicePageSize)
          setShipmentPage({ content: pageContent, totalElements: visible.length, totalPages, number: shipmentPageNumber, size: servicePageSize })
          setShipments(pageContent)
          if (user.role === 'WAREHOUSE_PARTNER' || user.role === 'CUSTOMER') {
            const delivered = visible.filter(shipment => shipment.status === 'DELIVERED').length
            const inTransit = visible.filter(shipment => shipment.status === 'IN_TRANSIT').length
            setShipmentSummary({ totalShipments: visible.length, delivered, inTransit, otherStatuses: visible.length - delivered - inTransit, deliveredPercentage: visible.length ? Math.round(delivered / visible.length * 10000) / 100 : 0 })
          }
        })
    const warehouseRequest = user.role === 'WAREHOUSE_PARTNER'
      ? warehousesApi.byManager(user.id).then(allWarehouses => {
          const start = warehousePageNumber * servicePageSize
          const pageContent = allWarehouses.slice(start, start + servicePageSize)
          setWarehousePage({ content: pageContent, totalElements: allWarehouses.length, totalPages: Math.ceil(allWarehouses.length / servicePageSize), number: warehousePageNumber, size: servicePageSize })
          setWarehouses(pageContent)
          const activeWarehouses = allWarehouses.filter(warehouse => warehouse.status === 'ACTIVE')
          const maxPackageCapacity = activeWarehouses.reduce((total, warehouse) => total + warehouse.maxPackageCapacity, 0)
          const occupiedPackageCount = activeWarehouses.reduce((total, warehouse) => total + warehouse.occupiedPackageCount, 0)
          const maxWeightCapacity = activeWarehouses.reduce((total, warehouse) => total + warehouse.maxWeightCapacity, 0)
          const occupiedWeight = activeWarehouses.reduce((total, warehouse) => total + warehouse.occupiedWeight, 0)
          setWarehouseUtilization({ maxPackageCapacity, occupiedPackageCount, maxWeightCapacity, occupiedWeight, packageUtilization: maxPackageCapacity ? Math.round(occupiedPackageCount / maxPackageCapacity * 10000) / 100 : 0, weightUtilization: maxWeightCapacity ? Math.round(occupiedWeight / maxWeightCapacity * 10000) / 100 : 0 })
        })
      : user.role === 'ADMIN'
        ? Promise.all([
            warehousesApi.page(warehousePageNumber, servicePageSize, { status: warehouseStatusFilter || undefined, sortBy: warehouseSortBy, sortOrder: warehouseSortOrder }),
            warehousesApi.all(),
          ]).then(([pageResult, allWarehouses]) => {
            setWarehousePage(pageResult)
            setWarehouses(pageResult.content)
            const maxPackageCapacity = allWarehouses.reduce((total, warehouse) => total + warehouse.maxPackageCapacity, 0)
            const occupiedPackageCount = allWarehouses.reduce((total, warehouse) => total + warehouse.occupiedPackageCount, 0)
            const maxWeightCapacity = allWarehouses.reduce((total, warehouse) => total + warehouse.maxWeightCapacity, 0)
            const occupiedWeight = allWarehouses.reduce((total, warehouse) => total + warehouse.occupiedWeight, 0)
            setWarehouseUtilization({ maxPackageCapacity, occupiedPackageCount, maxWeightCapacity, occupiedWeight, packageUtilization: maxPackageCapacity ? Math.round(occupiedPackageCount / maxPackageCapacity * 10000) / 100 : 0, weightUtilization: maxWeightCapacity ? Math.round(occupiedWeight / maxWeightCapacity * 10000) / 100 : 0 })
          })
        : warehousesApi.page(warehousePageNumber, servicePageSize, { status: warehouseStatusFilter || undefined, sortBy: warehouseSortBy, sortOrder: warehouseSortOrder }).then(result => { setWarehousePage(result); setWarehouses(result.content) })
    const requests: Promise<unknown>[] = [
      shipmentRequest,
      warehouseRequest,
      ...(user.role === 'ADMIN' ? [
        usersApi.page(userPageNumber, servicePageSize, { role: userRoleFilter || undefined, sortBy: userSortBy, sortOrder: userSortOrder }).then(result => { setUserPage(result); setUsers(result.content) }),
        usersApi.page(0, 1).then(result => setUserTotalCount(result.totalElements)),
      ] : []),
      ...(user.role === 'ADMIN' ? [shipmentsApi.summary().then(setShipmentSummary)] : []),
    ]
    const results = await Promise.allSettled(requests)
    const failed = results.find(x => x.status === 'rejected')
    if (failed?.status === 'rejected') setError((failed.reason as Error).message || 'Could not connect to a service.')
    setLoading(false)
  }
  useEffect(() => { void refresh() }, [user, shipmentPageNumber, warehousePageNumber, userPageNumber, shipmentStatusFilter, shipmentSortBy, shipmentSortOrder, warehouseStatusFilter, warehouseSortBy, warehouseSortOrder, userRoleFilter, userSortBy, userSortOrder])
  useEffect(() => { if (toast) { const timer = setTimeout(() => setToast(''), 3000); return () => clearTimeout(timer) } }, [toast])

  const filteredShipments = useMemo(() => shipments.filter(s => `${s.trackingId} ${s.receiver?.fullName} ${s.status}`.toLowerCase().includes(search.toLowerCase())), [shipments, search])
  const filteredWarehouses = useMemo(() => warehouses.filter(w => `${w.name} ${w.address?.city} ${w.status}`.toLowerCase().includes(search.toLowerCase())), [warehouses, search])
  const filteredUsers = useMemo(() => users.filter(u => `${u.fullName} ${u.email} ${u.role}`.toLowerCase().includes(search.toLowerCase())), [users, search])

  function onLogin(nextUser: User, token: string) { saveToken(token); localStorage.setItem('northstar-user', JSON.stringify(nextUser)); setUser(nextUser) }
  function logout() {
    clearToken()
    setUser(null); setPage('Overview')
  }
  async function runAction(action: () => Promise<unknown>, success: string): Promise<boolean> {
    try { await action(); setModal(null); setToast(success); await refresh(); return true }
    catch (e) { setError((e as Error).message); return false }
  }
  function openCreate() { setModal({ kind: page === 'Warehouses' ? 'warehouse' : page === 'Users' ? 'user' : 'shipment' }) }
  async function importShipmentsCsv(file?: File) {
    if (!file) return
    setError('')
    try {
      const result = await shipmentsApi.importCsv(file)
      setToast(`Imported ${result.imported} shipments${result.failed ? `; ${result.failed} rows failed` : '.'}`)
      await refresh()
      if (result.errors.length) setError(result.errors.map(row => `CSV row ${row.row}: ${row.message}`).join(' | '))
    } catch (e) {
      setError((e as Error).message || 'Could not import the CSV file.')
    } finally {
      if (csvInput.current) csvInput.current.value = ''
    }
  }
  async function openOwnProfile() {
    try { setModal({ kind: 'user-self-edit', item: await usersApi.get(user!.id) }) }
    catch (e) { setError((e as Error).message || 'Could not load your profile.') }
  }

  if (!user || !savedToken()) return <Login onLogin={onLogin} />

  const role = user.role
  const canManageWarehouses = role === 'ADMIN' || role === 'WAREHOUSE_PARTNER'
  const availableNav = role === 'CUSTOMER' ? [{ name: 'My shipments' as Page, icon: Package }] : nav.filter(n => (!n.adminOnly || role === 'ADMIN') && (!n.warehousePartnerOrAdmin || canManageWarehouses))
  const activePage: Page = role === 'CUSTOMER' && page !== 'My shipments' ? 'My shipments' : page
  const pageNames: Record<Page, { eyebrow: string; title: string; subtitle: string }> = {
    Overview: { eyebrow: 'WORKSPACE / OVERVIEW', title: 'Good morning, ' + user.fullName.split(' ')[0], subtitle: 'Here’s what’s moving across your network today.' },
    Shipments: { eyebrow: 'WORKSPACE / SHIPMENTS', title: role === 'CUSTOMER' ? 'My shipments' : 'Shipment overview', subtitle: role === 'CUSTOMER' ? 'Follow every delivery from pickup to destination.' : 'Track deliveries and keep every order moving.' },
    'My shipments': { eyebrow: 'YOUR ACCOUNT / SHIPMENTS', title: 'My shipments', subtitle: 'Follow every delivery from pickup to destination.' },
    Warehouses: { eyebrow: 'NETWORK / WAREHOUSES', title: 'Warehouse network', subtitle: 'Manage locations, capacity, and availability.' },
    Users: { eyebrow: 'PEOPLE / USERS', title: 'User directory', subtitle: 'Manage accounts and their workspace roles.' },
  }
  const pageInfo = pageNames[activePage]
  return <div className="app-shell">
    <aside className={`sidebar ${drawer ? 'sidebar-open' : ''}`}>
      <div className="brand"><span className="brand-mark"><Package size={18} strokeWidth={2.5}/></span><span>Freightline<small>LOGISTICS OPERATIONS</small></span><button className="icon-button sidebar-close" onClick={() => setDrawer(false)} aria-label="Close navigation"><X size={18}/></button></div>
      <div className="workspace-switch"><span className="workspace-icon"><Boxes size={17}/></span><span><strong>Logistics workspace</strong><small>Operations</small></span></div>
      <p className="nav-label">WORKSPACE</p>
      <nav>{availableNav.map(item => <button key={item.name} className={`nav-item ${activePage === item.name || (item.name === 'Overview' && activePage === 'Overview') ? 'active' : ''}`} onClick={() => { setPage(item.name); setSearch(''); setDrawer(false) }}><item.icon size={18}/><span>{item.name}</span>{item.name === 'Shipments' && <span className="nav-count">{shipments.length}</span>}</button>)}</nav>
      <div className="sidebar-bottom"><div className="help-card"><div className="help-icon"><CircleHelp size={17}/></div><strong>Need access or help?</strong><p>Contact your workspace administrator for account and service support.</p></div><div className="profile"><div className="avatar">{user.fullName.split(' ').map(n => n[0]).slice(0, 2).join('').toUpperCase()}</div><div className="profile-info"><strong>{user.fullName}</strong><small>{roleName(user.role)}</small></div><button className="icon-button" aria-label="Account menu" onClick={() => setMenuOpen(!menuOpen)}><Settings2 size={17}/></button>{menuOpen && <div className="profile-menu"><span>{user.email}</span><button onClick={() => { setMenuOpen(false); void openOwnProfile() }}>My profile</button><button onClick={logout}><LogOut size={15}/>{import.meta.env.DEV ? 'Switch user' : 'Sign out'}</button></div>}</div></div>
    </aside>
    {drawer && <button className="scrim" onClick={() => setDrawer(false)} aria-label="Close navigation overlay"/>}
    <main className="main-area"><header className="topbar"><button className="icon-button menu-trigger" onClick={() => setDrawer(true)} aria-label="Open navigation"><Menu size={20}/></button><div className="crumb"><span>Freightline</span><span className="slash">/</span><strong>{activePage}</strong></div><div className="topbar-right"><span className="live-indicator">{loading ? 'Updating workspace' : 'Logistics workspace'}</span><div className="top-avatar">{user.fullName.slice(0, 1).toUpperCase()}</div></div></header>
      <section className="page-content"><div className="page-heading"><div><div className="eyebrow">{pageInfo.eyebrow}</div><h1>{pageInfo.title}</h1><p>{pageInfo.subtitle}</p></div><div className="toolbar-actions">{activePage === 'Shipments' && role === 'ADMIN' && <><input ref={csvInput} type="file" accept=".csv,text/csv" hidden onChange={event => void importShipmentsCsv(event.target.files?.[0])}/><button className="secondary-button" onClick={() => csvInput.current?.click()}>Import CSV</button></>}{((activePage === 'Users' && role === 'ADMIN') || (activePage === 'Warehouses' && canManageWarehouses) || ((activePage === 'Shipments' || activePage === 'My shipments') && role !== 'WAREHOUSE_PARTNER')) && <button className="primary-button" onClick={openCreate}><Plus size={17}/>{activePage === 'Warehouses' ? 'Add warehouse' : activePage === 'Users' ? 'Add user' : 'Create shipment'}</button>}</div></div>
        {error && <div className="error-banner"><span><strong>Connection issue</strong> {error}</span><button onClick={() => void refresh()}>Retry</button><button className="icon-button" onClick={() => setError('')} aria-label="Dismiss"><X size={16}/></button></div>}
        {activePage === 'Overview' && <Overview shipments={shipments} warehouses={warehouses} userTotalCount={userTotalCount} shipmentSummary={shipmentSummary} warehouseUtilization={warehouseUtilization} loading={loading} role={role} setPage={setPage} />}
        {(activePage === 'Shipments' || activePage === 'My shipments') && <ShipmentList shipments={filteredShipments} loading={loading} role={role} search={search} setSearch={setSearch} statusFilter={shipmentStatusFilter} setStatusFilter={v => { setShipmentStatusFilter(v); setShipmentPageNumber(0) }} sortBy={shipmentSortBy} setSortBy={v => { setShipmentSortBy(v); setShipmentPageNumber(0) }} sortOrder={shipmentSortOrder} setSortOrder={v => { setShipmentSortOrder(v); setShipmentPageNumber(0) }} page={shipmentPage} onPageChange={setShipmentPageNumber} onOpen={item => setModal({ kind: 'shipment-detail', item })} onCreate={openCreate} />}
        {activePage === 'Warehouses' && <WarehouseList warehouses={filteredWarehouses} loading={loading} search={search} setSearch={setSearch} statusFilter={warehouseStatusFilter} setStatusFilter={v => { setWarehouseStatusFilter(v); setWarehousePageNumber(0) }} sortBy={warehouseSortBy} setSortBy={v => { setWarehouseSortBy(v); setWarehousePageNumber(0) }} sortOrder={warehouseSortOrder} setSortOrder={v => { setWarehouseSortOrder(v); setWarehousePageNumber(0) }} page={warehousePage} onPageChange={setWarehousePageNumber} onOpen={item => setModal({ kind: 'warehouse-detail', item })} onCreate={openCreate} />}
        {activePage === 'Users' && <UserList users={filteredUsers} loading={loading} search={search} setSearch={setSearch} roleFilter={userRoleFilter} setRoleFilter={v => { setUserRoleFilter(v); setUserPageNumber(0) }} sortBy={userSortBy} setSortBy={v => { setUserSortBy(v); setUserPageNumber(0) }} sortOrder={userSortOrder} setSortOrder={v => { setUserSortOrder(v); setUserPageNumber(0) }} page={userPage} onPageChange={setUserPageNumber} onOpen={item => setModal({ kind: 'user-detail', item })} onCreate={openCreate} />}
      </section>
    </main>
    {modal && <Modal modal={modal} users={users} warehouses={warehouses} role={role} currentUser={user} onUserUpdated={updatedUser => { setUser(updatedUser); localStorage.setItem('northstar-user', JSON.stringify(updatedUser)) }} onUserDeleted={logout} onClose={() => setModal(null)} runAction={runAction} />}
    {toast && <div className="toast"><ShieldCheck size={17}/>{toast}</div>}
  </div>
}

function Login({ onLogin }: { onLogin: (user: User, token: string) => void }) {
  const [mode, setMode] = useState<'login' | 'register'>('login')
  const [fullName, setFullName] = useState('')
  const [phone, setPhone] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(e: React.FormEvent) {
    e.preventDefault()
    setBusy(true); setError(''); setNotice('')
    try {
      if (mode === 'register') {
        await register({ fullName, email, phone, password })
        setMode('login'); setPassword(''); setNotice('Account created. Sign in with your email and password.')
      } else {
        const result = await login(email, password)
        onLogin(result.user, result.token)
      }
    } catch (err) {
      setError((err as Error).message || (mode === 'register' ? 'Unable to create your account.' : 'Unable to sign in. Check your details and try again.'))
    } finally { setBusy(false) }
  }

  return <div className="login-page"><div className="login-art"><div className="login-brand"><span className="brand-mark"><Package size={19}/></span><span>Freightline</span></div><div className="art-content"><div className="art-chip">OPERATIONS CONSOLE</div><h1>Logistics,<br/><em>in clear view.</em></h1><p>Shipments, warehouse capacity, and delivery progress in one place.</p><div className="route-card"><div className="route-head"><span>SHIPMENT FLOW</span><span>01 — 04</span></div><div className="route-line"><i/><i/><i/><i/></div><div className="route-labels"><span>Booked</span><span>Warehouse</span><span>In transit</span><span>Delivered</span></div><div className="route-foot"><Truck size={15}/><span>One workspace for the people moving every order.</span></div></div></div><div className="art-footer"><span>FREIGHTLINE</span><span>SHIPMENTS · WAREHOUSES · PEOPLE</span></div></div><div className="login-form-side"><div className="login-form-wrap"><div className="mobile-login-brand"><span className="brand-mark"><Package size={18}/></span> Freightline</div><div className="eyebrow">{mode === 'login' ? 'ACCOUNT ACCESS' : 'NEW CUSTOMER'}</div><h2>{mode === 'login' ? 'Sign in' : 'Create an account'}</h2><p className="login-hint">{mode === 'login' ? 'Use your registered email and password.' : 'Create a customer account to start shipping.'}</p><form onSubmit={submit}>{mode === 'register' && <><label>Full name<input required autoComplete="name" value={fullName} onChange={e => setFullName(e.target.value)} placeholder="Your name"/></label><label>Phone number<input type="tel" autoComplete="tel" value={phone} onChange={e => setPhone(e.target.value)} placeholder="Your phone number"/></label></>}<label>Email address<input type="email" required autoComplete="email" placeholder="you@company.com" value={email} onChange={e => setEmail(e.target.value)}/></label><label>Password<input type="password" required autoComplete={mode === 'login' ? 'current-password' : 'new-password'} minLength={mode === 'register' ? 8 : undefined} placeholder={mode === 'login' ? 'Enter your password' : 'At least 8 characters'} value={password} onChange={e => setPassword(e.target.value)}/></label>{error && <div className="login-error" role="alert">{error}</div>}{notice && <div className="login-secure" role="status">{notice}</div>}<button className="primary-button login-submit" disabled={busy}>{busy ? mode === 'register' ? 'Creating account…' : 'Signing in…' : mode === 'login' ? 'Sign in' : 'Create account'}<ArrowRight size={16}/></button></form><div className="login-secure"><ShieldCheck size={15}/> Your account details are handled securely.</div><p className="login-hint">{mode === 'login' ? 'New customer?' : 'Already have an account?'} <button type="button" className="text-button" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError(''); setNotice('') }}>{mode === 'login' ? 'Create an account' : 'Sign in'}</button></p></div><div className="login-foot">For access support, contact your workspace administrator.</div></div></div>
}

function Overview({ shipments, warehouses, userTotalCount, shipmentSummary, warehouseUtilization, loading, role, setPage }: { shipments: Shipment[]; warehouses: Warehouse[]; userTotalCount: number; shipmentSummary: ShipmentSummary | null; warehouseUtilization: WarehouseUtilization | null; loading: boolean; role: Role; setPage: (page: Page) => void }) {
  const delivered = shipmentSummary?.delivered ?? 0
  const inTransit = shipmentSummary?.inTransit ?? 0
  const occupancy = warehouseUtilization?.weightUtilization ?? 0
  const recent = shipments.slice(0, 5)
  return <><DispatchHero role={role} loading={loading} summary={shipmentSummary} inTransit={inTransit} delivered={delivered} latest={role === 'CUSTOMER' ? recent[0] : undefined} warehouses={warehouses} occupancy={occupancy} setPage={setPage}/><div className="metric-grid"><Metric label="Total shipments" value={loading ? '—' : (shipmentSummary?.totalShipments ?? 0).toLocaleString()} trend="Across your network" icon={Package} tone="blue"/><Metric label="In transit" value={loading ? '—' : inTransit.toLocaleString()} trend="Currently on the move" icon={Truck} tone="violet"/><Metric label="Delivered" value={loading ? '—' : delivered.toLocaleString()} trend="Successfully completed" icon={ShieldCheck} tone="green"/><Metric label={role === 'CUSTOMER' ? 'Latest update' : 'Warehouse capacity'} value={loading ? '—' : role === 'CUSTOMER' ? (recent[0] ? titleCase(recent[0].status) : '—') : `${occupancy}%`} trend={role === 'CUSTOMER' ? 'Shipment status' : `${warehouses.length} active locations`} icon={role === 'CUSTOMER' ? Activity : Building2} tone="orange"/></div>
    <div className="overview-grid"><section className="panel shipments-panel"><div className="panel-heading"><div><h2>{role === 'CUSTOMER' ? 'Recent shipments' : 'Recent activity'}</h2><p>A quick look at what’s happening.</p></div><button className="text-button" onClick={() => setPage(role === 'CUSTOMER' ? 'My shipments' : 'Shipments')}>View all <ArrowRight size={15}/></button></div><ShipmentTable shipments={recent} onOpen={() => setPage(role === 'CUSTOMER' ? 'My shipments' : 'Shipments')}/></section>
    {(role === 'ADMIN' || role === 'WAREHOUSE_PARTNER') && <section className="panel capacity-panel"><div className="panel-heading"><div><h2>Warehouse capacity</h2><p>Weight utilization across locations.</p></div><button className="icon-button" onClick={() => setPage('Warehouses')} aria-label="View warehouses"><ArrowRight size={17}/></button></div>{warehouses.slice(0, 4).map(w => { const percent = w.maxWeightCapacity ? Math.min(100, Math.round(w.occupiedWeight / w.maxWeightCapacity * 100)) : 0; return <div className="capacity-row" key={w.id}><div className="capacity-name"><span className="location-pin"><Building2 size={15}/></span><div><strong>{w.name}</strong><small>{w.address?.city || 'Location not set'}</small></div><span className={`status-pill ${w.status.toLowerCase()}`}>{titleCase(w.status)}</span></div><div className="progress-line"><i style={{ width: `${percent}%` }}/></div><div className="capacity-numbers"><span>{w.occupiedWeight.toLocaleString()} kg used</span><span>{percent}%</span></div></div> })}{warehouses.length === 0 && <EmptyState text="No warehouse data to show yet."/>}</section>}</div>
    <div className="bottom-grid"><section className="panel tracking-panel"><div className="panel-heading"><div><h2>Delivery performance</h2><p>Shipment status at a glance.</p></div><span className="period-badge"><Clock3 size={14}/> All time</span></div><div className="performance"><div className="donut" style={{ '--progress': `${shipmentSummary?.deliveredPercentage ?? 0}%` } as React.CSSProperties}><div><strong>{shipmentSummary?.deliveredPercentage ?? 0}%</strong><small>DELIVERED</small></div></div><div className="performance-legend"><Legend color="green" label="Delivered" value={delivered}/><Legend color="blue" label="In transit" value={inTransit}/><Legend color="gray" label="Other statuses" value={(shipmentSummary?.otherStatuses ?? 0)}/></div></div></section><section className="panel quick-panel"><div className="panel-heading"><div><h2>Quick actions</h2><p>Jump into your daily workflow.</p></div></div><button className="quick-action" onClick={() => setPage('Shipments')}><span className="quick-icon blue-bg"><Package size={17}/></span><span><strong>Manage shipments</strong><small>View and track deliveries</small></span><ArrowRight size={16}/></button>{(role === 'ADMIN' || role === 'WAREHOUSE_PARTNER') && <button className="quick-action" onClick={() => setPage('Warehouses')}><span className="quick-icon orange-bg"><Building2 size={17}/></span><span><strong>Warehouse network</strong><small>Capacity and locations</small></span><ArrowRight size={16}/></button>}{role === 'ADMIN' && <button className="quick-action" onClick={() => setPage('Users')}><span className="quick-icon violet-bg"><Users size={17}/></span><span><strong>User directory</strong><small>{userTotalCount.toLocaleString()} accounts</small></span><ArrowRight size={16}/></button>}</section></div></>
}
function DispatchHero({ role, loading, summary, inTransit, delivered, latest, warehouses, occupancy, setPage }: { role: Role; loading: boolean; summary: ShipmentSummary | null; inTransit: number; delivered: number; latest?: Shipment; warehouses: Warehouse[]; occupancy: number; setPage: (page: Page) => void }) {
  // Keep this visual grounded in the real latest shipment, with a useful empty state when there is no data.
  const reached = (stages: string[]) => latest ? stages.includes(latest.status) : false
  const routeProgress: Record<string, number> = { CREATED: 0, PICKUP_SCHEDULED: 10, PICKED_UP: 25, AT_WAREHOUSE: 42, DISPATCHED: 58, IN_TRANSIT: 73, OUT_FOR_DELIVERY: 90, DELIVERED: 100, DELIVERY_FAILED: 90, CANCELLED: 0, RETURNED: 35 }
  return <section className="dispatch-hero">
    <div className="dispatch-copy">
      <div className="dispatch-kicker"><span className="dispatch-pulse"/>{role === 'CUSTOMER' ? 'YOUR DELIVERY DESK' : 'NETWORK SNAPSHOT'}<span className="dispatch-date">{new Date().toLocaleDateString(undefined, { weekday: 'short', month: 'short', day: 'numeric' })}</span></div>
      <h2>{role === 'CUSTOMER' ? <>Your deliveries,<br/>in motion.</> : <>A clearer view<br/>of the operation.</>}</h2>
      <p>{role === 'CUSTOMER' ? 'Follow the latest checkpoint and keep every delivery in sight.' : 'A working view of shipments moving through your network.'}</p>
      <button className="dispatch-action" onClick={() => setPage(role === 'CUSTOMER' ? 'My shipments' : 'Shipments')}>{role === 'CUSTOMER' ? 'Track a shipment' : 'Open shipment board'}<ArrowRight size={16}/></button>
      <div className="dispatch-stats"><div><strong>{loading ? '—' : (summary?.totalShipments ?? 0).toLocaleString()}</strong><span>SHIPMENTS</span></div><div><strong>{loading ? '—' : inTransit.toLocaleString()}</strong><span>IN TRANSIT</span></div><div><strong>{loading ? '—' : delivered.toLocaleString()}</strong><span>DELIVERED</span></div></div>
    </div>
    <div className="dispatch-visual" aria-label={role === 'CUSTOMER' ? 'Latest shipment progress' : 'Warehouse capacity overview'}>
      <div className="dispatch-visual-top"><span>{role === 'CUSTOMER' ? 'LATEST SHIPMENT' : 'WAREHOUSE CAPACITY'}</span><span className="visual-index">{loading ? 'SYNCING' : role === 'CUSTOMER' ? 'YOUR ROUTE' : 'NETWORK'} <i/></span></div>
      {role === 'CUSTOMER' && latest ? <>
        <div className="spotlight-id"><Package size={16}/><strong>{latest.trackingId}</strong><StatusPill status={latest.status}/></div>
        <div className="route-graphic"><div className="route-origin"><i/><span>ORIGIN</span></div><div className="route-track"><i className={latest.status === 'DELIVERED' ? 'complete' : ''} style={{ left: `${routeProgress[latest.status] ?? 0}%` }}/></div><div className="route-destination"><i/><span>{latest.receiver?.city || 'DESTINATION'}</span></div></div>
        <div className="route-stages"><span className="reached">Booked</span><span className={reached(['PICKED_UP','AT_WAREHOUSE','DISPATCHED','IN_TRANSIT','OUT_FOR_DELIVERY','DELIVERED']) ? 'reached' : ''}>Collected</span><span className={reached(['AT_WAREHOUSE','DISPATCHED','IN_TRANSIT','OUT_FOR_DELIVERY','DELIVERED']) ? 'reached' : ''}>At hub</span><span className={reached(['IN_TRANSIT','OUT_FOR_DELIVERY','DELIVERED']) ? 'reached' : ''}>On route</span><span className={latest.status === 'DELIVERED' ? 'reached' : ''}>Delivered</span></div>
        <div className="spotlight-meta"><span>{latest.receiver?.fullName || 'Recipient pending'}</span><span>{latest.weight?.toLocaleString() || '—'} kg</span></div>
      </> : role === 'CUSTOMER' ? <div className="route-empty"><Package size={28}/><strong>No shipments yet</strong><span>Your latest delivery will appear here.</span></div> : <div className="capacity-spotlight">
        <div className="capacity-overview"><div className="capacity-ring" style={{ '--capacity': `${Math.min(100, occupancy)}%` } as React.CSSProperties}><div><strong>{loading ? '—' : `${Math.round(occupancy)}%`}</strong><small>WEIGHT USED</small></div></div><div className="capacity-summary"><strong>{warehouses.length} locations</strong><span>Across the managed network</span><button className="capacity-link" onClick={() => setPage('Warehouses')}>View warehouses <ArrowRight size={13}/></button></div></div>
        <div className="capacity-warehouse-list">{warehouses.slice(0, 3).map(warehouse => { const used = warehouse.maxWeightCapacity ? Math.min(100, Math.round(warehouse.occupiedWeight / warehouse.maxWeightCapacity * 100)) : 0; return <div className="capacity-warehouse" key={warehouse.id}><span>{warehouse.name}</span><div><i style={{ width: `${used}%` }}/></div><strong>{used}%</strong></div> })}{warehouses.length === 0 && <span className="capacity-no-data">No warehouse locations available.</span>}</div>
      </div>}
      <div className="dispatch-orbit orbit-one"/><div className="dispatch-orbit orbit-two"/>
    </div>
  </section>
}

function Metric({ label, value, trend, icon: Icon, tone }: { label: string; value: string; trend: string; icon: typeof Package; tone: string }) { return <div className="metric-card"><div className="metric-top"><span>{label}</span><span className={`metric-icon ${tone}`}><Icon size={18}/></span></div><strong className="metric-value">{value}</strong><div className="metric-trend"><ArrowUpRight size={14}/>{trend}</div></div> }
function Legend({ color, label, value }: { color: string; label: string; value: number }) { return <div className="legend-row"><i className={color}/><span>{label}</span><strong>{value}</strong></div> }

function SearchBox({ value, onChange, placeholder = 'Search…' }: { value: string; onChange: (v: string) => void; placeholder?: string }) { return <div className="search-box"><Search size={16}/><input value={value} onChange={e => onChange(e.target.value)} placeholder={placeholder}/><kbd>⌘ K</kbd></div> }
function ShipmentList({ shipments, loading, role, search, setSearch, statusFilter, setStatusFilter, sortBy, setSortBy, sortOrder, setSortOrder, page, onPageChange, onOpen, onCreate }: { shipments: Shipment[]; loading: boolean; role: Role; search: string; setSearch: (s: string) => void; statusFilter: string; setStatusFilter: (s: string) => void; sortBy: string; setSortBy: (s: string) => void; sortOrder: 'ASC' | 'DESC'; setSortOrder: (s: 'ASC' | 'DESC') => void; page: PageResponse<Shipment> | null; onPageChange: (page: number) => void; onOpen: (s: Shipment) => void; onCreate: () => void }) {
  const totalPages = Math.max(1, page?.totalPages ?? 1)
  return <section className="panel data-panel"><div className="list-toolbar"><div className="filter-tabs"><span className="selected">{role === 'CUSTOMER' ? 'My shipments' : 'All shipments'} <b>{page?.totalElements ?? 0}</b></span><select className="list-filter-select" aria-label="Filter shipments by status" value={statusFilter} onChange={e => setStatusFilter(e.target.value)}><option value="">All statuses</option>{shipmentStatuses.map(status => <option key={status} value={status}>{titleCase(status)}</option>)}</select></div><div className="toolbar-actions"><SearchBox value={search} onChange={setSearch} placeholder="Search shipments?"/><SortControls sortBy={sortBy} setSortBy={setSortBy} sortOrder={sortOrder} setSortOrder={setSortOrder} options={ [['createdAt', 'Created date'], ['trackingId', 'Tracking ID'], ['status', 'Status'], ['weight', 'Weight']]}/>{role !== 'WAREHOUSE_PARTNER' && <button className="primary-button small" onClick={onCreate}><Plus size={16}/> New shipment</button>}</div></div><ShipmentTable shipments={shipments} loading={loading} onSelect={onOpen}/>{!loading && shipments.length === 0 && <EmptyState text="No shipments found. Create one to get started."/>}<Pager page={page?.number ?? 0} totalPages={totalPages} onChange={onPageChange}/></section>
}
function ShipmentTable({ shipments, loading, onSelect, onOpen }: { shipments: Shipment[]; loading?: boolean; onSelect?: (s: Shipment) => void; onOpen?: () => void }) { return <div className="table-wrap"><table><thead><tr><th>TRACKING ID</th><th>RECIPIENT</th><th>DESTINATION</th><th>STATUS</th><th>CREATED</th><th/></tr></thead><tbody>{loading && <tr><td colSpan={6} className="table-empty">Loading shipments…</td></tr>}{!loading && shipments.map(s => <tr key={s.id} onClick={() => onSelect?.(s)} className={onSelect ? 'clickable' : ''}><td><span className="tracking-id"><Package size={15}/>{s.trackingId}</span></td><td><strong>{s.receiver?.fullName || '—'}</strong></td><td>{[s.receiver?.city, s.receiver?.country].filter(Boolean).join(', ') || '—'}</td><td><StatusPill status={s.status}/></td><td>{displayDate(s.createdAt)}</td><td><button className="row-arrow" onClick={e => { e.stopPropagation(); onSelect ? onSelect(s) : onOpen?.() }} aria-label="View shipment"><ArrowRight size={16}/></button></td></tr>)}</tbody></table></div> }
function StatusPill({ status }: { status?: string }) { const normalized = (status || '').toLowerCase(); const group = normalized === 'delivered' ? 'success' : ['in_transit', 'out_for_delivery', 'dispatched', 'picked_up'].includes(normalized) ? 'progress' : ['cancelled', 'delivery_failed'].includes(normalized) ? 'danger' : 'neutral'; return <span className={`status-pill ${group}`}><i/>{titleCase(status)}</span> }
function WarehouseList({ warehouses, loading, search, setSearch, statusFilter, setStatusFilter, sortBy, setSortBy, sortOrder, setSortOrder, page, onPageChange, onOpen, onCreate }: { warehouses: Warehouse[]; loading: boolean; search: string; setSearch: (s: string) => void; statusFilter: string; setStatusFilter: (s: string) => void; sortBy: string; setSortBy: (s: string) => void; sortOrder: 'ASC' | 'DESC'; setSortOrder: (s: 'ASC' | 'DESC') => void; page: PageResponse<Warehouse> | null; onPageChange: (page: number) => void; onOpen: (w: Warehouse) => void; onCreate: () => void }) {
  const totalPages = Math.max(1, page?.totalPages ?? 1)
  return <section className="panel data-panel"><div className="list-toolbar"><div className="filter-tabs"><span className="selected">All locations <b>{page?.totalElements ?? 0}</b></span><select className="list-filter-select" aria-label="Filter warehouses by status" value={statusFilter} onChange={e => setStatusFilter(e.target.value)}><option value="">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option><option value="MAINTENANCE">Maintenance</option><option value="FULL">Full</option></select></div><div className="toolbar-actions"><SearchBox value={search} onChange={setSearch} placeholder="Search locations?"/><SortControls sortBy={sortBy} setSortBy={setSortBy} sortOrder={sortOrder} setSortOrder={setSortOrder} options={ [['name', 'Name'], ['status', 'Status'], ['maxWeightCapacity', 'Weight capacity'], ['maxPackageCapacity', 'Package capacity']]}/><button className="primary-button small" onClick={onCreate}><Plus size={16}/> Add warehouse</button></div></div><div className="warehouse-grid">{loading && <div className="empty-state">Loading warehouses?</div>}{!loading && warehouses.map(w => <WarehouseCard key={w.id} warehouse={w} onClick={() => onOpen(w)}/>)}{!loading && !warehouses.length && <EmptyState text="No warehouses found."/>}</div><Pager page={page?.number ?? 0} totalPages={totalPages} onChange={onPageChange}/></section>
}
function WarehouseCard({ warehouse: w, onClick }: { warehouse: Warehouse; onClick: () => void }) { const weight = w.maxWeightCapacity ? Math.min(100, Math.round(w.occupiedWeight / w.maxWeightCapacity * 100)) : 0; const packs = w.maxPackageCapacity ? Math.min(100, Math.round(w.occupiedPackageCount / w.maxPackageCapacity * 100)) : 0; return <button className="warehouse-card" onClick={onClick}><div className="warehouse-card-top"><span className="warehouse-symbol"><Building2 size={19}/></span><StatusPill status={w.status}/></div><h3>{w.name}</h3><p>{[w.address?.city, w.address?.state].filter(Boolean).join(', ') || 'Address not provided'}</p><div className="warehouse-divider"/><div className="capacity-mini"><div><span>Weight capacity</span><strong>{w.occupiedWeight.toLocaleString()} <small>/ {w.maxWeightCapacity.toLocaleString()} kg</small></strong><i><b style={{ width: `${weight}%` }}/></i></div><div><span>Package capacity</span><strong>{w.occupiedPackageCount} <small>/ {w.maxPackageCapacity} packages</small></strong><i><b style={{ width: `${packs}%` }}/></i></div></div></button> }
function UserList({ users, loading, search, setSearch, roleFilter, setRoleFilter, sortBy, setSortBy, sortOrder, setSortOrder, page, onPageChange, onOpen, onCreate }: { users: User[]; loading: boolean; search: string; setSearch: (s: string) => void; roleFilter: Role | ''; setRoleFilter: (s: Role | '') => void; sortBy: string; setSortBy: (s: string) => void; sortOrder: 'ASC' | 'DESC'; setSortOrder: (s: 'ASC' | 'DESC') => void; page: PageResponse<User> | null; onPageChange: (page: number) => void; onOpen: (u: User) => void; onCreate: () => void }) {
  const totalPages = Math.max(1, page?.totalPages ?? 1)
  return <section className="panel data-panel"><div className="list-toolbar"><div className="filter-tabs"><span className="selected">All users <b>{page?.totalElements ?? 0}</b></span><select className="list-filter-select" aria-label="Filter users by role" value={roleFilter} onChange={e => setRoleFilter(e.target.value as Role | '')}><option value="">All roles</option><option value="ADMIN">Admin</option><option value="CUSTOMER">Customer</option><option value="WAREHOUSE_PARTNER">Warehouse partner</option></select></div><div className="toolbar-actions"><SearchBox value={search} onChange={setSearch} placeholder="Search users\u2026"/><SortControls sortBy={sortBy} setSortBy={setSortBy} sortOrder={sortOrder} setSortOrder={setSortOrder} options={ [['fullName', 'Name'], ['email', 'Email'], ['role', 'Role'], ['createdAt', 'Created date']]}/><button className="primary-button small" onClick={onCreate}><Plus size={16}/> Add user</button></div></div><div className="table-wrap"><table><thead><tr><th>NAME</th><th>EMAIL</th><th>PHONE</th><th>ROLE</th><th>JOINED</th><th/></tr></thead><tbody>{loading && <tr><td colSpan={6} className="table-empty">Loading users\u2026</td></tr>}{!loading && users.map(u => <tr key={u.id} className="clickable" onClick={() => onOpen(u)}><td><span className="customer-cell"><span className="avatar small-avatar">{u.fullName.slice(0, 1).toUpperCase()}</span><strong>{u.fullName}</strong></span></td><td>{u.email}</td><td>{u.phone || '\u2014'}</td><td><span className="role-tag">{roleName(u.role)}</span></td><td>{displayDate(u.createdAt)}</td><td><span className="row-arrow"><ArrowRight size={16}/></span></td></tr>)}</tbody></table></div>{!loading && !users.length && <EmptyState text="No users found."/>}<Pager page={page?.number ?? 0} totalPages={totalPages} onChange={onPageChange}/></section>
}
function SortControls({ sortBy, setSortBy, sortOrder, setSortOrder, options }: { sortBy: string; setSortBy: (value: string) => void; sortOrder: 'ASC' | 'DESC'; setSortOrder: (value: 'ASC' | 'DESC') => void; options: [string, string][] }) {
  return <div className="sort-controls"><select className="list-filter-select" aria-label="Sort records by" value={sortBy} onChange={e => setSortBy(e.target.value)}>{options.map(([value, label]) => <option key={value} value={value}>Sort: {label}</option>)}</select><button type="button" className="secondary-button sort-order-button" onClick={() => setSortOrder(sortOrder === 'ASC' ? 'DESC' : 'ASC')}>{sortOrder === 'ASC' ? 'Ascending ↑' : 'Descending ↓'}</button></div>
}
function Pager({ page, totalPages, onChange }: { page: number; totalPages: number; onChange: (page: number) => void }) {
  if (totalPages <= 1) return null
  return <div className="pagination-controls"><button className="secondary-button" disabled={page === 0} onClick={() => onChange(page - 1)}>Previous</button><span>Page {page + 1} of {totalPages}</span><button className="secondary-button" disabled={page >= totalPages - 1} onClick={() => onChange(page + 1)}>Next</button></div>
}
function EmptyState({ text }: { text: string }) { return <div className="empty-state"><span><Package size={20}/></span>{text}</div> }

function Modal({ modal, users, warehouses, role, currentUser, onUserUpdated, onUserDeleted, onClose, runAction }: { modal: { kind: string; item?: unknown }; users: User[]; warehouses: Warehouse[]; role: Role; currentUser: User; onUserUpdated: (user: User) => void; onUserDeleted: () => void; onClose: () => void; runAction: (fn: () => Promise<unknown>, success: string) => Promise<boolean> }) {
  const [busy, setBusy] = useState(false); const [kind, setKind] = useState(modal.kind); const item = modal.item as Shipment | Warehouse | User | undefined
  const [availability, setAvailability] = useState<string>('')
  const submit = async (e: React.FormEvent<HTMLFormElement>) => { e.preventDefault(); setBusy(true); const form = new FormData(e.currentTarget); const val = (k: string) => String(form.get(k) || ''); const id = item?.id; let action: () => Promise<unknown>; let message = 'Changes saved.'
    if (kind === 'user') { const data: Record<string, unknown> = { fullName: val('fullName'), email: val('email'), phone: val('phone'), role: val('role') }; if (val('password')) data.password = val('password'); action = () => usersApi.create(data as never); message = 'User created.' }
    else if (kind === 'user-edit' || kind === 'user-self-edit') { const data: Record<string, unknown> = { fullName: val('fullName'), email: val('email'), phone: val('phone') }; if (val('password')) data.password = val('password'); action = () => usersApi.update(id!, data as never) }
    else if (kind === 'warehouse') { const data = { name: val('name'), address: { address: val('address'), city: val('city'), state: val('state'), postal_Code: val('postal_Code') }, maxPackageCapacity: Number(val('maxPackageCapacity')), maxWeightCapacity: Number(val('maxWeightCapacity')), managerId: val('managerId') || null }; action = () => warehousesApi.create(data); message = 'Warehouse created.' }
    else if (kind === 'warehouse-edit') { const data = { name: val('name'), address: { address: val('address'), city: val('city'), state: val('state'), postal_Code: val('postal_Code') }, managerId: val('managerId') || null, status: val('status'), maxPackageCapacity: Number(val('maxPackageCapacity')), maxWeightCapacity: Number(val('maxWeightCapacity')) }; action = () => warehousesApi.update(id!, data) }
    else if (kind === 'shipment') { const data = { originWarehouseId: val('originWarehouseId'), weight: Number(val('weight')), receiver: { fullName: val('fullName'), address: val('address'), city: val('city'), state: val('state'), country: val('country'), postalCode: Number(val('postalCode')) } }; action = () => shipmentsApi.create(data); message = 'Shipment created.' }
    else { const data = { weight: Number(val('weight')), receiver: { fullName: val('fullName'), address: val('address'), city: val('city'), state: val('state'), country: val('country'), postalCode: Number(val('postalCode')) } }; action = () => shipmentsApi.update(id!, data) }
    const saved = await runAction(action, message)
    if (saved && kind === 'user-self-edit') {
      try { onUserUpdated(await usersApi.get(id!)) }
      catch (err) { /* Keep the saved profile in place if the follow-up read fails. */ }
    }
    setBusy(false)
  }
  async function deactivateOwnAccount() {
    if (!window.confirm('Deactivate your account? You will need an administrator to restore it.')) return
    setBusy(true)
    if (await runAction(() => usersApi.remove(currentUser.id), 'Account deactivated.')) onUserDeleted()
    setBusy(false)
  }
  async function permanentlyDeleteOwnAccount() {
    if (!window.confirm('Permanently delete your account and its profile data? This cannot be undone.')) return
    setBusy(true)
    if (await runAction(() => usersApi.permanentRemove(currentUser.id), 'Account permanently deleted.')) onUserDeleted()
    setBusy(false)
  }
  const isDetail = kind.endsWith('detail'); const title = kind === 'user' ? 'Add user' : kind === 'user-self-edit' ? 'My profile' : kind === 'warehouse' ? 'Add warehouse' : kind === 'shipment' ? 'Create shipment' : kind === 'shipment-edit' ? 'Edit shipment' : kind === 'warehouse-edit' ? 'Edit warehouse' : kind === 'user-edit' ? 'Edit user' : kind === 'shipment-detail' ? 'Shipment details' : kind === 'warehouse-detail' ? 'Warehouse details' : 'User details'
  const canManageRecord = role === 'ADMIN' || (role === 'WAREHOUSE_PARTNER' && kind === 'warehouse-detail' && (item as Warehouse).managerId === currentUser.id) || (role === 'CUSTOMER' && kind === 'shipment-detail' && (item as Shipment).userId === currentUser.id)
  return <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) onClose() }}><section className={`modal ${isDetail ? 'detail-modal' : ''}`}><div className="modal-heading"><div><span className="eyebrow">{isDetail ? 'RECORD DETAILS' : 'WORKSPACE / NEW RECORD'}</span><h2>{title}</h2></div><button className="icon-button" onClick={onClose} aria-label="Close dialog"><X size={18}/></button></div>
    {isDetail && kind === 'shipment-detail' && <ShipmentDetail item={item as Shipment} role={role} onStatusUpdate={status => { void runAction(() => shipmentsApi.updateStatus(item!.id, status), 'Shipment status updated.') }} />}
    {isDetail && kind === 'warehouse-detail' && <WarehouseDetail item={item as Warehouse} onAvailability={async weight => { try { const yes = await warehousesApi.availability(item!.id, weight); setAvailability(yes ? 'Capacity is available for this shipment.' : 'This warehouse does not have enough available capacity.'); } catch (e) { setAvailability((e as Error).message) } }} onReserve={weight => { void runAction(() => warehousesApi.reserve(item!.id, weight), 'Warehouse capacity reserved.') }} onDecrease={weight => { void runAction(() => warehousesApi.decrease(item!.id, weight), 'Warehouse capacity updated.') }} availability={availability}/>}
    {isDetail && kind === 'user-detail' && <UserDetail item={item as User}/>}
    {!isDetail && <form className="modal-form" onSubmit={submit}>{kind.startsWith('user') && <><label>Full name<input name="fullName" required defaultValue={(item as User)?.fullName}/></label><label>Email address<input type="email" name="email" required defaultValue={(item as User)?.email}/></label><label>Phone number<input name="phone" defaultValue={(item as User)?.phone}/></label><label>Password<input type="password" name="password" required={kind === 'user'} placeholder={kind === 'user-self-edit' || kind === 'user-edit' ? 'Leave blank to keep current' : 'Create a temporary password'}/></label></>}
    {kind.startsWith('warehouse') && <><label>Warehouse name<input name="name" required defaultValue={(item as Warehouse)?.name}/></label><label>Street address<input name="address" defaultValue={(item as Warehouse)?.address?.address}/></label><div className="form-row"><label>City<input name="city" defaultValue={(item as Warehouse)?.address?.city}/></label><label>State<input name="state" defaultValue={(item as Warehouse)?.address?.state}/></label></div><div className="form-row"><label>Postal code<input name="postal_Code" defaultValue={(item as Warehouse)?.address?.postal_Code}/></label><label>Manager<select name="managerId" defaultValue={role === 'ADMIN' ? (item as Warehouse)?.managerId || '' : currentUser.id}>{role === 'ADMIN' && <option value="">Unassigned</option>}{(role === 'ADMIN' ? users : [currentUser]).map(u => <option key={u.id} value={u.id}>{u.fullName}</option>)}</select></label></div>{kind === 'warehouse-edit' && <label>Status<select name="status" defaultValue={(item as Warehouse)?.status}><option>ACTIVE</option><option>INACTIVE</option><option>MAINTENANCE</option><option>FULL</option></select></label>}<div className="form-row"><label>Max packages<input type="number" min="1" name="maxPackageCapacity" required defaultValue={(item as Warehouse)?.maxPackageCapacity}/></label><label>Max weight (kg)<input type="number" min="1" name="maxWeightCapacity" required defaultValue={(item as Warehouse)?.maxWeightCapacity}/></label></div></>}
    {kind.startsWith('shipment') && <>{kind === 'shipment' && <div className="form-row"><label>Origin warehouse<select name="originWarehouseId" required defaultValue=""><option value="">Select warehouse</option>{warehouses.map(w => <option key={w.id} value={w.id}>{w.name}{w.address?.city ? ` · ${w.address.city}` : ''}</option>)}</select></label></div>}<label>Recipient name<input name="fullName" required defaultValue={(item as Shipment)?.receiver?.fullName}/></label><label>Street address<input name="address" required defaultValue={(item as Shipment)?.receiver?.address}/></label><div className="form-row"><label>City<input name="city" required defaultValue={(item as Shipment)?.receiver?.city}/></label><label>State<input name="state" defaultValue={(item as Shipment)?.receiver?.state}/></label></div><div className="form-row"><label>Country<input name="country" defaultValue={(item as Shipment)?.receiver?.country}/></label><label>Postal code<input type="number" name="postalCode" defaultValue={(item as Shipment)?.receiver?.postalCode}/></label></div><label>Shipment weight (kg)<input type="number" min="0.1" step="0.1" name="weight" required defaultValue={(item as Shipment)?.weight}/></label></>}
    <div className="modal-actions">{kind === 'user-self-edit' && <><button type="button" className="danger-button" disabled={busy} onClick={() => void deactivateOwnAccount()}>Deactivate my account</button><button type="button" className="danger-button" disabled={busy} onClick={() => void permanentlyDeleteOwnAccount()}>Delete permanently</button></>}<button type="button" className="secondary-button" onClick={onClose}>Cancel</button><button className="primary-button" disabled={busy}>{busy ? 'Saving…' : modal.kind === 'shipment' ? 'Create shipment' : modal.kind === 'warehouse' ? 'Add warehouse' : modal.kind === 'user' ? 'Add user' : 'Save changes'}</button></div></form>}
    {isDetail && <div className="detail-actions">{canManageRecord && <><button className="secondary-button" onClick={() => setKind(kind.replace('-detail', '-edit'))}>Edit</button><button className="danger-button" onClick={() => { if (!window.confirm('Delete this record?')) return; const recordKind = kind.replace('-detail', ''); if (recordKind === 'shipment') void runAction(() => shipmentsApi.remove(item!.id), 'Shipment deleted.'); if (recordKind === 'warehouse') void runAction(() => warehousesApi.remove(item!.id), 'Warehouse deleted.'); if (recordKind === 'user') void runAction(() => usersApi.remove(item!.id), 'Customer deleted.') }}>Delete</button><button className="danger-button" onClick={() => { if (!window.confirm('Permanently delete this record? This cannot be undone.')) return; const recordKind = kind.replace('-detail', ''); if (recordKind === 'shipment') void runAction(() => shipmentsApi.permanentRemove(item!.id), 'Shipment permanently deleted.'); if (recordKind === 'warehouse') void runAction(() => warehousesApi.permanentRemove(item!.id), 'Warehouse permanently deleted.'); if (recordKind === 'user') void runAction(() => usersApi.permanentRemove(item!.id), 'Customer permanently deleted.') }}>Delete permanently</button></>}<button className="primary-button" onClick={onClose}>Done</button></div>}
  </section></div>
}
function ShipmentDetail({ item: s, role, onStatusUpdate }: { item: Shipment; role: Role; onStatusUpdate: (status: ShipmentStatus) => void }) {
  const [status, setStatus] = useState<ShipmentStatus>(s.status)
  return <><div className="detail-summary"><div className="detail-icon"><Package size={21}/></div><div><span className="eyebrow">{s.trackingId}</span><h3>{s.receiver?.fullName}</h3><StatusPill status={s.status}/></div></div><div className="detail-facts"><div><small>DESTINATION</small><strong>{[s.receiver?.address, s.receiver?.city, s.receiver?.state, s.receiver?.country, s.receiver?.postalCode].filter(Boolean).join(', ')}</strong></div><div><small>SHIPMENT WEIGHT</small><strong>{s.weight} kg</strong></div><div><small>CREATED</small><strong>{displayDate(s.createdAt)}</strong></div></div><div className="timeline-heading"><h3>Tracking history</h3><span>Latest updates</span></div><div className="timeline">{(s.trackingHistory || []).slice().reverse().map((t, i) => <div className="timeline-item" key={`${t.status}-${i}`}><span className={`timeline-dot ${i === 0 ? 'current' : ''}`}/><div><strong>{titleCase(t.status)}</strong><p>{t.description || 'Shipment update'}</p>{t.location && <small>{t.location} · </small>}<small>{t.timeStamp ? new Date(t.timeStamp).toLocaleString() : ''}</small></div></div>)}{!s.trackingHistory?.length && <EmptyState text="No tracking updates yet."/>}</div>{role === 'WAREHOUSE_PARTNER' || role === 'ADMIN' ? <div className="capacity-tools"><h3>Update shipment status</h3><label>Status<select value={status} onChange={e => setStatus(e.target.value as ShipmentStatus)}>{shipmentStatuses.map(value => <option key={value} value={value}>{titleCase(value)}</option>)}</select></label><div className="tool-buttons"><button className="primary-button" onClick={() => onStatusUpdate(status)}>Save status</button></div></div> : <div className="read-only-note"><Activity size={15}/> Shipment status updates are available to warehouse partners.</div>}</>
}
function WarehouseDetail({ item: w, onAvailability, onReserve, onDecrease, availability }: { item: Warehouse; onAvailability: (n: number) => void; onReserve: (n: number) => void; onDecrease: (n: number) => void; availability: string }) { const [weight, setWeight] = useState('1'); return <><div className="detail-summary"><div className="detail-icon"><Building2 size={21}/></div><div><span className="eyebrow">WAREHOUSE LOCATION</span><h3>{w.name}</h3><StatusPill status={w.status}/></div></div><div className="detail-facts"><div><small>ADDRESS</small><strong>{[w.address?.address, w.address?.city, w.address?.state, w.address?.postal_Code].filter(Boolean).join(', ') || 'Not provided'}</strong></div><div><small>PACKAGE CAPACITY</small><strong>{w.occupiedPackageCount} / {w.maxPackageCapacity}</strong></div><div><small>WEIGHT CAPACITY</small><strong>{w.occupiedWeight} / {w.maxWeightCapacity} kg</strong></div></div><div className="capacity-tools"><h3>Capacity tools</h3><label>Shipment weight (kg)<input type="number" min="0.1" step="0.1" value={weight} onChange={e => setWeight(e.target.value)}/></label><div className="tool-buttons"><button className="secondary-button" onClick={() => onAvailability(Number(weight))}>Check availability</button><button className="secondary-button" onClick={() => onReserve(Number(weight))}>Reserve capacity</button><button className="secondary-button" onClick={() => onDecrease(Number(weight))}>Release capacity</button></div>{availability && <p className="availability-message">{availability}</p>}</div></> }
function UserDetail({ item: u }: { item: User }) { return <><div className="detail-summary"><div className="avatar detail-avatar">{u.fullName.slice(0, 1).toUpperCase()}</div><div><span className="eyebrow">USER ACCOUNT</span><h3>{u.fullName}</h3><span className="role-tag">{roleName(u.role)}</span></div></div><div className="detail-facts"><div><small>EMAIL ADDRESS</small><strong>{u.email}</strong></div><div><small>PHONE NUMBER</small><strong>{u.phone || 'Not provided'}</strong></div><div><small>MEMBER SINCE</small><strong>{displayDate(u.createdAt)}</strong></div></div></> }
