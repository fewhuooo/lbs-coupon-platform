<template>
  <div class="flex flex-col lg:flex-row gap-5 lg:items-stretch lg:h-[640px]">
    <!-- Left Column: Location & Interactive 5KM Map -->
    <section class="flex-1 w-full min-w-0 bg-white border border-washi-line rounded-xl p-4 flex flex-col gap-3">
      <div class="flex flex-wrap items-center justify-between gap-3 shrink-0">
        <div>
          <h2 class="text-base font-medium text-sumi">选择位置</h2>
          <p class="text-xs text-stone mt-0.5">
            点击地图或拖动红点，查看附近 5 公里可领优惠券
          </p>
        </div>

        <button
          type="button"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-washi-line bg-washi-bar hover:bg-washi text-xs text-sumi transition"
          :disabled="locating"
          @click="locateByBrowser"
        >
          <LocateFixed class="w-3.5 h-3.5 text-akacha" />
          {{ locating ? '定位中...' : '定位到我' }}
        </button>
      </div>

      <div class="h-[420px] lg:h-auto lg:flex-1 min-h-0">
        <LbsMapPicker
          mode="consumer"
          :lat="lat"
          :lng="lng"
          :radius-km="radiusKm"
          :stores="nearbyResult?.allStores || []"
          height="100%"
          @update:location="onMapRelocate"
        />
      </div>
    </section>

    <!-- Right Column: Minimalist Mobile H5 Feed -->
    <section
      class="w-full max-w-[440px] mx-auto lg:mx-0 lg:w-[400px] shrink-0 bg-white border border-washi-line rounded-xl overflow-hidden flex flex-col"
    >
      <!-- H5 Top Header -->
      <div class="px-4 py-3.5 bg-washi-bar border-b border-washi-line shrink-0">
        <div class="flex items-center justify-between gap-2">
          <div class="flex items-center gap-1.5 min-w-0">
            <MapPin class="w-4 h-4 text-akacha shrink-0" />
            <span class="text-sm font-medium text-sumi truncate">{{ currentLocationName }}</span>
            <span class="shrink-0 text-[11px] px-1.5 py-0.5 rounded bg-matcha-soft text-matcha">
              {{ radiusKm }} 公里
            </span>
          </div>
          <span class="text-[11px] text-stone tabular-nums shrink-0">
            附近 {{ nearbyResult?.nearbyStores.length ?? 0 }} 家门店
          </span>
        </div>

        <!-- H5 Sub Tabs -->
        <div class="mt-3 grid grid-cols-2 gap-2">
          <button
            type="button"
            class="py-1.5 rounded-lg text-xs border transition"
            :class="
              activeTab === 'nearby'
                ? 'bg-white border-washi-line text-sumi font-medium'
                : 'border-transparent text-stone hover:text-sumi'
            "
            @click="activeTab = 'nearby'"
          >
            附近可领 ({{ nearbyResult?.coupons.length ?? 0 }})
          </button>
          <button
            type="button"
            class="py-1.5 rounded-lg text-xs border transition"
            :class="
              activeTab === 'wallet'
                ? 'bg-white border-washi-line text-sumi font-medium'
                : 'border-transparent text-stone hover:text-sumi'
            "
            @click="switchToWallet"
          >
            我的卡包 ({{ myCoupons.length }})
          </button>
        </div>
      </div>

      <!-- Nearby Coupons Tab -->
      <div v-if="activeTab === 'nearby'" class="p-4 space-y-3 flex-1 overflow-y-auto bg-washi/70">
        <div class="flex items-center justify-between text-xs text-stone pb-1">
          <div class="flex items-center gap-2">
            <button
              type="button"
              class="px-2 py-0.5 rounded transition"
              :class="sortBy === 'distance' ? 'bg-white text-sumi font-medium border border-washi-line' : 'hover:text-sumi'"
              @click="sortBy = 'distance'"
            >
              离我最近
            </button>
            <button
              type="button"
              class="px-2 py-0.5 rounded transition"
              :class="sortBy === 'discount' ? 'bg-white text-sumi font-medium border border-washi-line' : 'hover:text-sumi'"
              @click="sortBy = 'discount'"
            >
              优惠力度
            </button>
          </div>

          <label class="inline-flex items-center gap-1.5 cursor-pointer select-none">
            <input v-model="onlyClaimable" type="checkbox" class="accent-akacha rounded" />
            <span>只看可领</span>
          </label>
        </div>

        <div v-if="loadingNearby && !nearbyResult" class="py-14 text-center text-xs text-stone">
          正在查找附近优惠券...
        </div>

        <div
          v-else-if="displayedCoupons.length === 0"
          class="py-14 px-4 text-center space-y-2 border border-dashed border-washi-line rounded-xl bg-white/80"
        >
          <Compass class="w-7 h-7 text-stone-light mx-auto stroke-[1.5]" />
          <p class="text-sm text-sumi">附近 5 公里暂无优惠券</p>
          <p class="text-xs text-stone">试试在左侧地图换个位置看看</p>
        </div>

        <div
          v-else
          class="space-y-3 transition-opacity"
          :class="{ 'opacity-60 pointer-events-none': loadingNearby }"
        >
          <CouponCard
            v-for="coupon in displayedCoupons"
            :key="coupon.id"
            :coupon="coupon"
            :claiming="claimingIds.has(coupon.id)"
            @select="selectedCoupon = $event"
            @claim="handleClaim"
          />
        </div>
      </div>

      <!-- My Wallet Tab -->
      <div v-else class="p-4 space-y-3 flex-1 overflow-y-auto bg-washi/70">
        <div v-if="loadingWallet && myCoupons.length === 0" class="py-14 text-center text-xs text-stone">
          正在加载卡包...
        </div>

        <div
          v-else-if="myCoupons.length === 0"
          class="py-14 px-4 text-center space-y-2 border border-dashed border-washi-line rounded-xl bg-white/80"
        >
          <Ticket class="w-7 h-7 text-stone-light mx-auto stroke-[1.5]" />
          <p class="text-sm text-sumi">还没有领取优惠券</p>
          <p class="text-xs text-stone">去附近看看有没有合适的券吧</p>
        </div>

        <div v-else class="space-y-3">
          <div
            v-for="item in myCoupons"
            :key="item.id"
            class="border border-washi-line rounded-xl p-3.5 bg-white space-y-2"
          >
            <div class="flex items-start justify-between gap-2">
              <div>
                <h4 class="text-sm font-medium text-sumi">{{ item.couponTitle }}</h4>
                <div class="mt-0.5 text-xs text-akacha font-medium tabular-nums">
                  {{ formatRule(item.couponType, item.thresholdAmount, item.discountValue) }}
                </div>
              </div>
              <span
                class="text-[11px] px-2 py-0.5 rounded-md shrink-0"
                :class="
                  item.status === 'UNUSED'
                    ? 'bg-matcha-soft text-matcha'
                    : 'bg-washi text-stone-light'
                "
              >
                {{ item.status === 'UNUSED' ? '可使用' : '已使用' }}
              </span>
            </div>

            <div class="text-xs text-stone space-y-1">
              <div>
                领取门店：<span class="text-sumi">{{ item.matchedStoreName }}</span>
                （距 {{ formatDistance(item.matchedDistanceMeters) }}）
              </div>
              <div class="truncate">
                可用门店：{{ item.applicableStoreNames.join('、') }}
              </div>
              <div class="truncate">
                适用商品：{{ item.applicableProductNames.join('、') }}
              </div>
            </div>

            <div class="pt-2 border-t border-washi-line flex items-center justify-between text-[11px] text-stone-light">
              <span>领取于 {{ item.claimedAt.slice(5, 16) }}</span>
              <button
                v-if="item.status === 'UNUSED'"
                type="button"
                class="px-3 py-1 rounded-md border border-akacha/40 text-akacha hover:bg-akacha-soft transition text-xs"
                :disabled="usingIds.has(item.id)"
                @click="handleUseCoupon(item)"
              >
                {{ usingIds.has(item.id) ? '核销中...' : '立即核销' }}
              </button>
              <span v-else>使用于 {{ item.usedAt?.slice(5, 16) }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- Coupon Detail Modal -->
    <div
      v-if="selectedCoupon"
      class="fixed inset-0 z-[1000] bg-sumi/30 backdrop-blur-[1px] flex items-center justify-center p-4"
      @click.self="selectedCoupon = null"
    >
      <div class="bg-white border border-washi-line rounded-xl max-w-lg w-full max-h-[85vh] flex flex-col overflow-hidden">
        <div class="px-5 py-4 bg-washi-bar border-b border-washi-line flex items-start justify-between gap-4">
          <div>
            <h3 class="text-base font-medium text-sumi">{{ selectedCoupon.title }}</h3>
            <p class="text-xs text-stone mt-0.5">
              {{ selectedCoupon.description || '在适用门店消费指定商品即可使用' }}
            </p>
          </div>
          <button
            type="button"
            class="text-stone hover:text-sumi p-1"
            @click="selectedCoupon = null"
          >
            <X class="w-4 h-4" />
          </button>
        </div>

        <div class="p-5 overflow-y-auto space-y-5 text-xs">
          <!-- Rule Summary -->
          <div class="p-3.5 rounded-lg bg-washi-bar border border-washi-line flex items-center justify-between">
            <div>
              <div class="text-lg font-semibold text-akacha tabular-nums">
                {{ formatRule(selectedCoupon.couponType, selectedCoupon.thresholdAmount, selectedCoupon.discountValue) }}
              </div>
              <div class="text-stone mt-1">
                有效期：{{ selectedCoupon.startTime.slice(0, 10) }} 至 {{ selectedCoupon.endTime.slice(0, 10) }}
              </div>
            </div>
            <div class="text-right text-stone tabular-nums">
              <div>剩 {{ selectedCoupon.remainingStock }} / {{ selectedCoupon.totalStock }} 张</div>
              <div class="mt-1">每人限领 {{ selectedCoupon.perUserLimit }} 张</div>
            </div>
          </div>

          <!-- Matched Stores Within 5KM -->
          <div>
            <h4 class="font-medium text-sumi mb-2">
              附近可用门店（{{ selectedCoupon.matchedStoreCount }} 家）
            </h4>
            <div class="space-y-2">
              <div
                v-for="(store, idx) in selectedCoupon.matchedStores"
                :key="store.id"
                class="p-2.5 rounded-lg border border-washi-line flex items-center justify-between gap-2"
              >
                <div class="min-w-0">
                  <div class="font-medium text-sumi flex items-center gap-1.5">
                    <span>{{ store.name }}</span>
                    <span
                      v-if="idx === 0"
                      class="text-[10px] px-1.5 py-0.5 rounded bg-matcha-soft text-matcha"
                    >
                      最近
                    </span>
                  </div>
                  <div class="text-stone truncate mt-0.5">{{ store.address }}</div>
                </div>
                <span class="shrink-0 text-matcha font-medium tabular-nums">
                  {{ formatDistance(store.distanceMeters) }}
                </span>
              </div>
            </div>
          </div>

          <!-- Applicable Products -->
          <div>
            <div class="flex items-center justify-between mb-2">
              <h4 class="font-medium text-sumi">适用商品</h4>
              <span class="text-[11px] px-2 py-0.5 rounded bg-washi text-stone">
                {{ selectedCoupon.productScope === 'ALL' ? '全场商品通用' : `指定 ${selectedCoupon.applicableProducts.length} 款商品` }}
              </span>
            </div>
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <div
                v-for="product in selectedCoupon.applicableProducts"
                :key="product.id"
                class="p-2.5 rounded-lg border border-washi-line flex items-center justify-between gap-2"
              >
                <div class="min-w-0">
                  <div class="text-sumi truncate">{{ product.name }}</div>
                  <div class="text-[11px] text-stone-light">{{ product.category }}</div>
                </div>
                <span class="shrink-0 text-sumi tabular-nums">¥{{ product.price.toFixed(0) }}</span>
              </div>
            </div>
          </div>
        </div>

        <div class="px-5 py-3.5 bg-washi-bar border-t border-washi-line flex items-center justify-end gap-2">
          <button
            type="button"
            class="px-4 py-1.5 rounded-lg border border-washi-line text-xs text-stone hover:text-sumi bg-white"
            @click="selectedCoupon = null"
          >
            关闭
          </button>
          <button
            type="button"
            class="px-4 py-1.5 rounded-lg text-xs transition"
            :class="
              selectedCoupon.claimable
                ? 'bg-akacha hover:bg-akacha-hover text-white'
                : 'bg-washi text-stone-light cursor-not-allowed'
            "
            :disabled="!selectedCoupon.claimable || claimingIds.has(selectedCoupon.id)"
            @click="handleClaim(selectedCoupon)"
          >
            {{
              selectedCoupon.claimable
                ? claimingIds.has(selectedCoupon.id)
                  ? '领取中...'
                  : '立即领取'
                : selectedCoupon.unclaimableReason === 'SOLD_OUT'
                  ? '已抢光'
                  : '已领取'
            }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { Compass, LocateFixed, MapPin, Ticket, X } from 'lucide-vue-next'
import LbsMapPicker from '../components/LbsMapPicker.vue'
import CouponCard from '../components/CouponCard.vue'
import { consumerApi } from '../api/consumer'
import { ApiError } from '../api/http'
import { useToast } from '../composables/useToast'
import type { CouponType, NearbyCoupon, NearbyQueryResult, UserCoupon } from '../types'

const props = defineProps<{
  userId: string
}>()

const toast = useToast()

// Default Guangzhou Tianhe Sports Center coordinates
const lat = ref(23.132)
const lng = ref(113.3245)
const radiusKm = ref(5)
const currentLocationName = ref('天河体育中心')

const activeTab = ref<'nearby' | 'wallet'>('nearby')
const sortBy = ref<'distance' | 'discount'>('distance')
const onlyClaimable = ref(false)

const locating = ref(false)
const loadingNearby = ref(false)
const loadingWallet = ref(false)
const claimingIds = ref<Set<number>>(new Set())
const usingIds = ref<Set<number>>(new Set())

const nearbyResult = ref<NearbyQueryResult | null>(null)
const myCoupons = ref<UserCoupon[]>([])
const selectedCoupon = ref<NearbyCoupon | null>(null)

let nearbySeq = 0
let walletSeq = 0
const pendingIdempotencyKeys = new Map<number, string>()

const displayedCoupons = computed(() => {
  const list = [...(nearbyResult.value?.coupons || [])]
  const filtered = onlyClaimable.value ? list.filter((c) => c.claimable) : list
  filtered.sort((a, b) => {
    const claimDiff = Number(b.claimable) - Number(a.claimable)
    if (claimDiff !== 0) return claimDiff
    if (sortBy.value === 'discount') {
      const scoreA = a.couponType === 'DISCOUNT' ? (10 - a.discountValue) * 10 : a.discountValue
      const scoreB = b.couponType === 'DISCOUNT' ? (10 - b.discountValue) * 10 : b.discountValue
      if (scoreB !== scoreA) return scoreB - scoreA
    }
    return a.nearestDistanceMeters - b.nearestDistanceMeters
  })
  return filtered
})

async function fetchNearby() {
  const seq = ++nearbySeq
  loadingNearby.value = true
  try {
    const res = await consumerApi.getNearbyCoupons(
      lat.value,
      lng.value,
      radiusKm.value,
      props.userId,
    )
    if (seq !== nearbySeq) return
    nearbyResult.value = res
    if (selectedCoupon.value) {
      const updated = res.coupons.find((c) => c.id === selectedCoupon.value?.id)
      selectedCoupon.value = updated || null
    }
  } catch (err) {
    if (seq === nearbySeq) {
      toast.error((err as Error).message)
    }
  } finally {
    if (seq === nearbySeq) {
      loadingNearby.value = false
    }
  }
}

async function fetchWallet() {
  const seq = ++walletSeq
  loadingWallet.value = true
  try {
    const res = await consumerApi.getMyCoupons(props.userId)
    if (seq !== walletSeq) return
    myCoupons.value = res
  } catch (err) {
    if (seq === walletSeq) {
      toast.error((err as Error).message)
    }
  } finally {
    if (seq === walletSeq) {
      loadingWallet.value = false
    }
  }
}

function onMapRelocate(pos: { lat: number; lng: number }) {
  currentLocationName.value = `已选位置 (${pos.lat.toFixed(4)}, ${pos.lng.toFixed(4)})`
  lat.value = pos.lat
  lng.value = pos.lng
  fetchNearby()
}

function locateByBrowser() {
  if (!navigator.geolocation) {
    toast.info('当前浏览器暂不支持定位，请直接在地图上点选位置')
    return
  }
  locating.value = true
  navigator.geolocation.getCurrentPosition(
    (position) => {
      locating.value = false
      const nextLat = Number(position.coords.latitude.toFixed(6))
      const nextLng = Number(position.coords.longitude.toFixed(6))
      lat.value = nextLat
      lng.value = nextLng
      currentLocationName.value = '当前位置'
      toast.success('已定位到当前位置')
      fetchNearby()
    },
    () => {
      locating.value = false
      toast.info('未能获取定位，可直接在地图上点选位置')
    },
    { timeout: 6000 },
  )
}

async function handleClaim(coupon: NearbyCoupon) {
  if (claimingIds.value.has(coupon.id)) return
  const nextSet = new Set(claimingIds.value)
  nextSet.add(coupon.id)
  claimingIds.value = nextSet

  let idempotencyKey = pendingIdempotencyKeys.get(coupon.id)
  if (!idempotencyKey) {
    idempotencyKey =
      typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
        ? crypto.randomUUID()
        : `claim-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
    pendingIdempotencyKeys.set(coupon.id, idempotencyKey)
  }

  try {
    await consumerApi.claimCoupon(coupon.id, {
      userId: props.userId,
      lat: lat.value,
      lng: lng.value,
      radiusKm: radiusKm.value,
      idempotencyKey,
    })
    pendingIdempotencyKeys.delete(coupon.id)
    toast.success('领取成功')
    await Promise.all([fetchNearby(), fetchWallet()])
  } catch (err) {
    // Only clear key on deterministic rejection; keep it on timeout/409/5xx/network failure for safe retry
    if (err instanceof ApiError && err.status !== 408 && err.status !== 409 && err.status < 500) {
      pendingIdempotencyKeys.delete(coupon.id)
    }
    toast.error((err as Error).message)
  } finally {
    const doneSet = new Set(claimingIds.value)
    doneSet.delete(coupon.id)
    claimingIds.value = doneSet
  }
}

async function handleUseCoupon(item: UserCoupon) {
  if (usingIds.value.has(item.id)) return
  const nextSet = new Set(usingIds.value)
  nextSet.add(item.id)
  usingIds.value = nextSet
  try {
    await consumerApi.useCoupon(item.id, props.userId)
    toast.success('核销成功')
    await fetchWallet()
  } catch (err) {
    toast.error((err as Error).message)
  } finally {
    const doneSet = new Set(usingIds.value)
    doneSet.delete(item.id)
    usingIds.value = doneSet
  }
}

function switchToWallet() {
  activeTab.value = 'wallet'
  fetchWallet()
}

function formatDistance(meters: number) {
  return meters >= 1000 ? `${(meters / 1000).toFixed(2)}km` : `${Math.round(meters)}m`
}

function formatRule(type: CouponType, threshold: number, value: number) {
  if (type === 'DISCOUNT') {
    return threshold > 0 ? `满 ¥${threshold} 享 ${value} 折` : `${value} 折券`
  }
  if (type === 'FULL_REDUCTION') {
    return `满 ¥${threshold} 减 ¥${value}`
  }
  return `无门槛立减 ¥${value}`
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape' && selectedCoupon.value) {
    selectedCoupon.value = null
  }
}

watch(
  () => props.userId,
  () => {
    pendingIdempotencyKeys.clear()
    fetchNearby()
    fetchWallet()
  },
)

onMounted(() => {
  window.addEventListener('keydown', onKeydown)
  fetchNearby()
  fetchWallet()
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
})
</script>
