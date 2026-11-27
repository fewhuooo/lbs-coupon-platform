<template>
  <div
    class="bg-white border border-washi-line hover:border-[#D4CEC1] rounded-xl flex overflow-hidden transition-colors cursor-pointer"
    @click="$emit('select', coupon)"
  >
    <!-- Left Value Stub -->
    <div
      class="w-28 sm:w-32 shrink-0 bg-[#FCFBF8] px-3 py-4 flex flex-col items-center justify-center text-center"
    >
      <div class="text-akacha font-semibold tracking-tight tabular-nums leading-none">
        <template v-if="coupon.couponType === 'DISCOUNT'">
          <span class="text-2xl">{{ coupon.discountValue }}</span>
          <span class="text-xs ml-0.5">折</span>
        </template>
        <template v-else>
          <span class="text-xs mr-0.5">¥</span>
          <span class="text-2xl">{{ formatNumber(coupon.discountValue) }}</span>
        </template>
      </div>
      <div class="mt-1.5 text-[11px] text-stone leading-tight">
        {{ coupon.thresholdAmount > 0 ? `满 ${formatNumber(coupon.thresholdAmount)} 可用` : '无门槛立减' }}
      </div>
    </div>

    <!-- Right Details Body -->
    <div class="flex-1 min-w-0 relative border-l border-dashed border-[#DFD9CC] px-3.5 py-3.5 flex flex-col justify-between gap-2">
      <span class="ticket-notch-top"></span>
      <span class="ticket-notch-bottom"></span>

      <div>
        <div class="flex items-start justify-between gap-2">
          <h3 class="text-sm font-medium text-sumi leading-snug line-clamp-1">
            {{ coupon.title }}
          </h3>
          <span class="shrink-0 text-[10px] px-1.5 py-0.5 rounded bg-washi text-stone">
            {{ typeLabel }}
          </span>
        </div>

        <div class="mt-1.5 flex items-center gap-1.5 text-xs text-matcha">
          <MapPin class="w-3.5 h-3.5 shrink-0" />
          <span class="truncate">
            {{ coupon.nearestStore.name }} · {{ formatDistance(coupon.nearestDistanceMeters) }}
          </span>
          <span
            v-if="coupon.matchedStoreCount > 1"
            class="shrink-0 text-[10px] px-1.5 py-0.5 rounded bg-matcha-soft text-matcha"
          >
            {{ coupon.matchedStoreCount }}家店可用
          </span>
        </div>

        <div class="mt-1 text-[11px] text-stone truncate">
          {{ productSummary }}
        </div>
      </div>

      <div class="pt-1 flex items-center justify-between gap-2">
        <span class="text-[11px] text-stone-light tabular-nums">
          剩 {{ coupon.remainingStock }} 张 · 限领 {{ coupon.perUserLimit }} 张
        </span>

        <button
          type="button"
          class="shrink-0 text-xs px-3.5 py-1.5 rounded-lg transition"
          :class="buttonClass"
          :disabled="!coupon.claimable || claiming"
          @click.stop="$emit('claim', coupon)"
        >
          {{ buttonText }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { MapPin } from 'lucide-vue-next'
import type { NearbyCoupon } from '../types'

const props = defineProps<{
  coupon: NearbyCoupon
  claiming?: boolean
}>()

defineEmits<{
  (e: 'select', coupon: NearbyCoupon): void
  (e: 'claim', coupon: NearbyCoupon): void
}>()

const typeLabel = computed(() => {
  if (props.coupon.couponType === 'FULL_REDUCTION') return '满减'
  if (props.coupon.couponType === 'DISCOUNT') return '折扣'
  return '立减'
})

const productSummary = computed(() => {
  if (props.coupon.productScope === 'ALL') {
    return '全场商品通用'
  }
  const list = props.coupon.applicableProducts || []
  if (list.length === 0) return '暂无可用商品'
  if (list.length <= 2) return `限 ${list.map((p) => p.name).join('、')}`
  return `限 ${list[0].name} 等 ${list.length} 款商品`
})

const buttonText = computed(() => {
  if (props.claiming) return '领取中...'
  if (props.coupon.claimable) return '立即领取'
  return props.coupon.unclaimableReason === 'SOLD_OUT' ? '已抢光' : '已领取'
})

const buttonClass = computed(() => {
  if (props.coupon.claimable) {
    return 'bg-akacha hover:bg-akacha-hover text-white cursor-pointer'
  }
  if (props.coupon.unclaimableReason === 'LIMIT_REACHED') {
    return 'bg-matcha-soft text-matcha cursor-default'
  }
  return 'bg-washi text-stone-light cursor-not-allowed'
})

function formatDistance(meters: number) {
  return meters >= 1000 ? `${(meters / 1000).toFixed(2)}km` : `${Math.round(meters)}m`
}

function formatNumber(n: number) {
  return Number.isInteger(n) ? String(n) : n.toFixed(1)
}
</script>
