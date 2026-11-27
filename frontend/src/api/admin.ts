import { request } from './http'
import type {
  CouponAdmin,
  CouponSavePayload,
  DashboardStats,
  EntityStatus,
  Product,
  ProductSavePayload,
  Store,
  StoreSavePayload,
  UserCoupon,
} from '../types'

export const adminApi = {
  getDashboard() {
    return request<DashboardStats>('/api/admin/dashboard')
  },

  getClaimRecords(limit = 60) {
    return request<UserCoupon[]>(`/api/admin/claim-records?limit=${limit}`)
  },

  // Coupons
  listCoupons(keyword = '', status = '') {
    const params = new URLSearchParams()
    if (keyword.trim()) params.set('keyword', keyword.trim())
    if (status) params.set('status', status)
    const qs = params.toString()
    return request<CouponAdmin[]>(`/api/admin/coupons${qs ? `?${qs}` : ''}`)
  },

  createCoupon(payload: CouponSavePayload) {
    return request<CouponAdmin>('/api/admin/coupons', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },

  updateCoupon(id: number, payload: CouponSavePayload) {
    return request<CouponAdmin>(`/api/admin/coupons/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    })
  },

  updateCouponStatus(id: number, status: EntityStatus, version?: number) {
    return request<CouponAdmin>(`/api/admin/coupons/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify(version !== undefined ? { status, version } : { status }),
    })
  },

  deleteCoupon(id: number) {
    return request<void>(`/api/admin/coupons/${id}`, { method: 'DELETE' })
  },

  // Stores
  listStores(keyword = '', status = '') {
    const params = new URLSearchParams()
    if (keyword.trim()) params.set('keyword', keyword.trim())
    if (status) params.set('status', status)
    const qs = params.toString()
    return request<Store[]>(`/api/admin/stores${qs ? `?${qs}` : ''}`)
  },

  createStore(payload: StoreSavePayload) {
    return request<Store>('/api/admin/stores', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },

  updateStore(id: number, payload: StoreSavePayload) {
    return request<Store>(`/api/admin/stores/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    })
  },

  updateStoreStatus(id: number, status: EntityStatus, version?: number) {
    return request<Store>(`/api/admin/stores/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify(version !== undefined ? { status, version } : { status }),
    })
  },

  deleteStore(id: number) {
    return request<void>(`/api/admin/stores/${id}`, { method: 'DELETE' })
  },

  // Products
  listProducts(keyword = '', status = '') {
    const params = new URLSearchParams()
    if (keyword.trim()) params.set('keyword', keyword.trim())
    if (status) params.set('status', status)
    const qs = params.toString()
    return request<Product[]>(`/api/admin/products${qs ? `?${qs}` : ''}`)
  },

  createProduct(payload: ProductSavePayload) {
    return request<Product>('/api/admin/products', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },

  updateProduct(id: number, payload: ProductSavePayload) {
    return request<Product>(`/api/admin/products/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    })
  },

  updateProductStatus(id: number, status: EntityStatus, version?: number) {
    return request<Product>(`/api/admin/products/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify(version !== undefined ? { status, version } : { status }),
    })
  },

  deleteProduct(id: number) {
    return request<void>(`/api/admin/products/${id}`, { method: 'DELETE' })
  },
}
