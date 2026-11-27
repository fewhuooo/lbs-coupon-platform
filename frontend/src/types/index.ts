export type EntityStatus = 'ACTIVE' | 'INACTIVE'
export type CouponType = 'FULL_REDUCTION' | 'DISCOUNT' | 'CASH'
export type ScopeType = 'ALL' | 'SELECTED'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: number
}

export interface Store {
  id: number
  name: string
  address: string
  city: string
  lat: number
  lng: number
  status: EntityStatus
  version?: number
  createdAt: string
  updatedAt: string
}

export interface StoreWithDistance extends Store {
  distanceMeters: number
  inRange: boolean
}

export interface Product {
  id: number
  name: string
  sku: string
  category: string
  price: number
  status: EntityStatus
  version?: number
  createdAt: string
  updatedAt: string
}

export interface CouponAdmin {
  id: number
  title: string
  description: string
  couponType: CouponType
  thresholdAmount: number
  discountValue: number
  totalStock: number
  remainingStock: number
  perUserLimit: number
  startTime: string
  endTime: string
  status: EntityStatus
  storeScope: ScopeType
  productScope: ScopeType
  version?: number
  createdAt: string
  updatedAt: string
  storeIds: number[]
  stores: Store[]
  productIds: number[]
  products: Product[]
  claimedCount: number
}

export interface NearbyCoupon {
  id: number
  title: string
  description: string
  couponType: CouponType
  thresholdAmount: number
  discountValue: number
  totalStock: number
  remainingStock: number
  perUserLimit: number
  startTime: string
  endTime: string
  status: EntityStatus
  storeScope: ScopeType
  productScope: ScopeType
  nearestStore: StoreWithDistance
  nearestDistanceMeters: number
  matchedStoreCount: number
  totalBoundStoreCount: number
  matchedStores: StoreWithDistance[]
  applicableProducts: Product[]
  userClaimedCount: number
  claimable: boolean
  unclaimableReason: 'SOLD_OUT' | 'LIMIT_REACHED' | null
}

export interface NearbyQueryResult {
  userLat: number
  userLng: number
  radiusKm: number
  allStores: StoreWithDistance[]
  nearbyStores: StoreWithDistance[]
  coupons: NearbyCoupon[]
}

export interface UserCoupon {
  id: number
  userId: string
  couponId: number
  couponTitle: string
  couponType: CouponType
  thresholdAmount: number
  discountValue: number
  startTime: string
  endTime: string
  matchedStoreId: number
  matchedStoreName: string
  matchedDistanceMeters: number
  status: 'UNUSED' | 'USED'
  claimedAt: string
  usedAt: string | null
  storeScope: ScopeType
  productScope: ScopeType
  applicableStoreNames: string[]
  applicableProductNames: string[]
}

export interface DashboardStats {
  totalCoupons: number
  activeCoupons: number
  totalStores: number
  activeStores: number
  totalProducts: number
  activeProducts: number
  totalClaimed: number
  totalUsed: number
}

export interface StoreSavePayload {
  name: string
  address: string
  city: string
  lat: number
  lng: number
  status?: EntityStatus
  version?: number
}

export interface ProductSavePayload {
  name: string
  sku: string
  category: string
  price: number
  status?: EntityStatus
  version?: number
}

export interface CouponSavePayload {
  title: string
  description: string
  couponType: CouponType
  thresholdAmount: number
  discountValue: number
  totalStock: number
  remainingStock?: number
  perUserLimit: number
  startTime: string
  endTime: string
  status: EntityStatus
  storeScope: ScopeType
  productScope: ScopeType
  storeIds: number[]
  productIds: number[]
  version?: number
}
