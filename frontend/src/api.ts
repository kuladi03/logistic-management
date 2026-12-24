import type { Role, Shipment, ShipmentStatus, User, Warehouse } from './types'

const tokenKey = 'northstar-token'
export const servicePageSize = 10
export const savedToken = () => localStorage.getItem(tokenKey)
export function saveToken(token: string) { localStorage.setItem(tokenKey, token) }
export function clearToken() { localStorage.removeItem(tokenKey); localStorage.removeItem('northstar-user') }

async function request<T>(url: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  if (init.body && !(init.body instanceof FormData) && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json')
  const token = savedToken()
  if (token) headers.set('Authorization', `Bearer ${token}`)
  const response = await fetch(url, { ...init, headers })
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
  return request('/api/users/login', json('POST', { email, password }))
}
export async function register(data: { fullName: string; email: string; phone: string; password: string }): Promise<User> {
  return request('/api/users/register', json('POST', { ...data, role: 'CUSTOMER' }))
}
export const usersApi = {
  page: (page = 0, size = servicePageSize, filters: ListQuery = {}) => request<PageResponse<User>>(pageUrl('/api/users', page, size, filters)),
  all: (filters: ListQuery = {}) => readAllPages((page, size) => usersApi.page(page, size, filters)), get: (id: string) => request<User>(`/api/users/${id}`),
  create: (data: Partial<User> & { password: string }) => request<User>('/api/users/', json('POST', data)),
  update: (id: string, data: Partial<User> & { password?: string }) => request<User>(`/api/users/${id}`, json('PATCH', data)),
  remove: (id: string) => request<void>(`/api/users/${id}`, json('DELETE')),
  permanentRemove: (id: string) => request<void>(`/api/users/permanent/${id}`, json('DELETE')),
}
export const warehousesApi = {
  page: (page = 0, size = servicePageSize, filters: ListQuery = {}) => request<PageResponse<Warehouse>>(pageUrl('/api/warehouses', page, size, filters)),
  all: (filters: ListQuery = {}) => readAllPages((page, size) => warehousesApi.page(page, size, filters)), get: (id: string) => request<Warehouse>(`/api/warehouses/${id}`),
  byManager: (id: string) => request<Warehouse[]>(`/api/warehouses/manager/${id}`),
  create: (data: unknown) => request<Warehouse>('/api/warehouses/', json('POST', data)),
  update: (id: string, data: unknown) => request<Warehouse>(`/api/warehouses/${id}`, json('PATCH', data)),
  remove: (id: string) => request<void>(`/api/warehouses/${id}`, json('DELETE')),
  permanentRemove: (id: string) => request<void>(`/api/warehouses/permanent/${id}`, json('DELETE')),
  availability: (id: string, weight: number) => request<boolean>(`/api/warehouses/${id}/availability?weight=${weight}`),
  reserve: (id: string, weight: number) => request<Warehouse>(`/api/warehouses/${id}/reserve?weight=${weight}`, json('PUT')),
  decrease: (id: string, weight: number) => request<void>(`/api/warehouses/${id}/decrease?weight=${weight}`, json('DELETE')),
}
export const shipmentsApi = {
  importCsv: (file: File) => {
    const body = new FormData()
    body.append('file', file)
    return request<CsvImportResult>('/api/shipments/import/csv', { method: 'POST', body })
  },
  page: (page = 0, size = servicePageSize, filters: ListQuery = {}) => request<PageResponse<Shipment>>(pageUrl('/api/shipments', page, size, filters)),
  all: (filters: ListQuery = {}) => readAllPages((page, size) => shipmentsApi.page(page, size, filters)), get: (id: string) => request<Shipment>(`/api/shipments/${id}`),
  create: (data: unknown) => request<Shipment>('/api/shipments/', json('POST', data)),
  update: (id: string, data: unknown) => request<Shipment>(`/api/shipments/${id}`, json('PATCH', data)),
  updateStatus: (id: string, status: ShipmentStatus) => request<Shipment>(`/api/shipments/${id}/status`, json('PATCH', { status })),
  remove: (id: string) => request<void>(`/api/shipments/${id}`, json('DELETE')),
  permanentRemove: (id: string) => request<void>(`/api/shipments/permanent/${id}`, json('DELETE')),
  warehouse: (id: string) => request<Warehouse>(`/api/shipments/getWarehouse/${id}`),
  summary: () => request<ShipmentSummary>('/api/shipments/dashboard-summary'),
}
export const warehouseUtilizationApi = () => request<WarehouseUtilization>('/api/warehouses/utilization')

export function roleName(role?: Role) { return role === 'WAREHOUSE_PARTNER' ? 'WAREHOUSE PARTNER' : role || 'UNKNOWN' }
