import type { Role, Shipment, ShipmentStatus, User, Warehouse } from './types'

const tokenKey = 'northstar-token'
const userApi = (import.meta.env.VITE_USER_API_URL || '').replace(/\/$/, '')
const warehouseApi = (import.meta.env.VITE_WAREHOUSE_API_URL || '').replace(/\/$/, '')
const shipmentApi = (import.meta.env.VITE_SHIPMENT_API_URL || '').replace(/\/$/, '')
const usersUrl = (path: string) => userApi ? `${userApi}/users${path}` : `/api/users${path}`
const warehousesUrl = (path: string) => warehouseApi ? `${warehouseApi}/warehouses${path}` : `/api/warehouses${path}`
const shipmentsUrl = (path: string) => shipmentApi ? `${shipmentApi}/shipments${path}` : `/api/shipments${path}`
export const servicePageSize = 10
export const savedToken = () => localStorage.getItem(tokenKey)
export function saveToken(token: string) { localStorage.setItem(tokenKey, token) }
export function clearToken() { localStorage.removeItem(tokenKey); localStorage.removeItem('northstar-user') }

async function request<T>(url: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  if (init.body && !(init.body instanceof FormData) && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json')
  const token = savedToken()
  if (token) headers.set('Authorization', `Bearer ${token}`)
  const controller = new AbortController()
  const timeout = setTimeout(() => controller.abort(), 15_000)
  let response: Response
  try {
    response = await fetch(url, { ...init, headers, signal: controller.signal })
  } catch (error) {
    if (controller.signal.aborted) {
      throw new Error('The service did not respond in time. Please try again shortly.')
    }
    throw error
  } finally {
    clearTimeout(timeout)
  }
  if (!response.ok) {
    let detail = `${response.status} ${response.statusText}`
    try { const body = await response.json(); detail = body.message || body.error || detail } catch { /* Keep the HTTP status text. */ }
    throw new Error(detail)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}
const json = (method: string, value?: unknown): RequestInit => ({ method, body: value === undefined ? undefined : JSON.stringify(value) })

export type PageResponse<T> = { content: T[]; totalPages: number; totalElements: number; number: number; size: number }
export type ListQuery = { role?: Role; status?: string; sortBy?: string; sortOrder?: 'ASC' | 'DESC' }
export type ShipmentSummary = { totalShipments: number; inTransit: number; delivered: number; otherStatuses: number; deliveredPercentage: number }
export type WarehouseUtilization = { maxPackageCapacity: number; occupiedPackageCount: number; maxWeightCapacity: number; occupiedWeight: number; packageUtilization: number; weightUtilization: number }
export type CsvImportResult = { imported: number; failed: number; errors: { row: number; message: string }[] }
function pageUrl(path: string, page: number, size: number, filters: ListQuery = {}) {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  if (filters.role) params.set('role', filters.role)
  if (filters.status) params.set('status', filters.status)
  if (filters.sortBy) params.set('sortBy', filters.sortBy)
  if (filters.sortOrder) params.set('sortOrder', filters.sortOrder)
  return `${path}?${params.toString()}`
}
async function readAllPages<T>(loadPage: (page: number, size: number) => Promise<PageResponse<T>>): Promise<T[]> {
  const first = await loadPage(0, servicePageSize)
  const content = [...first.content]
  for (let page = 1; page < first.totalPages; page++) content.push(...(await loadPage(page, servicePageSize)).content)
  return content
}

export async function login(email: string, password: string): Promise<{ token: string; user: User }> {
  return request(usersUrl('/login'), json('POST', { email, password }))
}
export async function register(data: { fullName: string; email: string; phone: string; password: string }): Promise<User> {
  return request(usersUrl('/register'), json('POST', { ...data, role: 'CUSTOMER' }))
}
export const usersApi = {
  page: (page = 0, size = servicePageSize, filters: ListQuery = {}) => request<PageResponse<User>>(pageUrl(usersUrl(''), page, size, filters)),
  all: (filters: ListQuery = {}) => readAllPages((page, size) => usersApi.page(page, size, filters)), get: (id: string) => request<User>(usersUrl(`/${id}`)),
  create: (data: Partial<User> & { password: string }) => request<User>(usersUrl('/'), json('POST', data)),
  update: (id: string, data: Partial<User> & { password?: string }) => request<User>(usersUrl(`/${id}`), json('PATCH', data)),
  remove: (id: string) => request<void>(usersUrl(`/${id}`), json('DELETE')),
  permanentRemove: (id: string) => request<void>(usersUrl(`/permanent/${id}`), json('DELETE')),
}
export const warehousesApi = {
  page: (page = 0, size = servicePageSize, filters: ListQuery = {}) => request<PageResponse<Warehouse>>(pageUrl(warehousesUrl(''), page, size, filters)),
  all: (filters: ListQuery = {}) => readAllPages((page, size) => warehousesApi.page(page, size, filters)), get: (id: string) => request<Warehouse>(warehousesUrl(`/${id}`)),
  byManager: (id: string) => request<Warehouse[]>(warehousesUrl(`/manager/${id}`)),
  create: (data: unknown) => request<Warehouse>(warehousesUrl('/'), json('POST', data)),
  update: (id: string, data: unknown) => request<Warehouse>(warehousesUrl(`/${id}`), json('PATCH', data)),
  remove: (id: string) => request<void>(warehousesUrl(`/${id}`), json('DELETE')),
  permanentRemove: (id: string) => request<void>(warehousesUrl(`/permanent/${id}`), json('DELETE')),
  availability: (id: string, weight: number) => request<boolean>(warehousesUrl(`/${id}/availability?weight=${weight}`)),
  reserve: (id: string, weight: number) => request<Warehouse>(warehousesUrl(`/${id}/reserve?weight=${weight}`), json('PUT')),
  decrease: (id: string, weight: number) => request<void>(warehousesUrl(`/${id}/decrease?weight=${weight}`), json('DELETE')),
}
export const shipmentsApi = {
  importCsv: (file: File) => {
    const body = new FormData()
    body.append('file', file)
    return request<CsvImportResult>(shipmentsUrl('/import/csv'), { method: 'POST', body })
  },
  page: (page = 0, size = servicePageSize, filters: ListQuery = {}) => request<PageResponse<Shipment>>(pageUrl(shipmentsUrl(''), page, size, filters)),
  all: (filters: ListQuery = {}) => readAllPages((page, size) => shipmentsApi.page(page, size, filters)), get: (id: string) => request<Shipment>(shipmentsUrl(`/${id}`)),
  create: (data: unknown) => request<Shipment>(shipmentsUrl('/'), json('POST', data)),
  update: (id: string, data: unknown) => request<Shipment>(shipmentsUrl(`/${id}`), json('PATCH', data)),
  updateStatus: (id: string, status: ShipmentStatus) => request<Shipment>(shipmentsUrl(`/${id}/status`), json('PATCH', { status })),
  remove: (id: string) => request<void>(shipmentsUrl(`/${id}`), json('DELETE')),
  permanentRemove: (id: string) => request<void>(shipmentsUrl(`/permanent/${id}`), json('DELETE')),
  warehouse: (id: string) => request<Warehouse>(shipmentsUrl(`/getWarehouse/${id}`)),
  summary: () => request<ShipmentSummary>(shipmentsUrl('/dashboard-summary')),
}
export const warehouseUtilizationApi = () => request<WarehouseUtilization>(warehousesUrl('/utilization'))

export function roleName(role?: Role) { return role === 'WAREHOUSE_PARTNER' ? 'WAREHOUSE PARTNER' : role || 'UNKNOWN' }
