import { request } from './http'
import type { NearbyQueryResult, UserCoupon } from '../types'

export const consumerApi = {
  getNearbyCoupons(lat: number, lng: number, radiusKm: number, userId: string) {
    const params = new URLSearchParams({
      lat: String(lat),
      lng: String(lng),
      radiusKm: String(radiusKm),
      userId,
    })
    return request<NearbyQueryResult>(`/api/consumer/coupons/nearby?${params.toString()}`)
  },

  claimCoupon(
    couponId: number,
    payload: { userId: string; lat: number; lng: number; radiusKm: number; idempotencyKey?: string },
  ) {
    return request<UserCoupon>(`/api/consumer/coupons/${couponId}/claim`, {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },

  getMyCoupons(userId: string) {
    const params = new URLSearchParams({ userId })
    return request<UserCoupon[]>(`/api/consumer/my-coupons?${params.toString()}`)
  },

  useCoupon(userCouponId: number, userId: string) {
    const params = new URLSearchParams({ userId })
    return request<UserCoupon>(`/api/consumer/my-coupons/${userCouponId}/use?${params.toString()}`, {
      method: 'POST',
    })
  },
}
