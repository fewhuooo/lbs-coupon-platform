<template>
  <div class="relative w-full rounded-xl overflow-hidden border border-washi-line bg-[#EFECE4]" :style="{ height }">
    <div ref="mapEl" class="w-full h-full"></div>

    <!-- Quiet Japanese-style legend -->
    <div
      v-if="mode === 'consumer'"
      class="absolute bottom-3 left-3 z-[400] bg-white/95 backdrop-blur-sm px-3 py-1.5 rounded-lg border border-washi-line flex items-center gap-3 text-[11px] text-stone"
    >
      <span class="inline-flex items-center gap-1.5">
        <span class="w-2.5 h-2.5 rounded-full bg-akacha inline-block"></span>我的位置
      </span>
      <span class="inline-flex items-center gap-1.5">
        <span class="w-2.5 h-2.5 rounded-full bg-matcha inline-block"></span>{{ radiusKm }} 公里内门店
      </span>
      <span class="inline-flex items-center gap-1.5">
        <span class="w-2.5 h-2.5 rounded-full bg-[#B8B2A6] inline-block"></span>超出范围
      </span>
    </div>

    <div
      v-else
      class="absolute bottom-3 left-3 z-[400] bg-white/95 px-3 py-1.5 rounded-lg border border-washi-line text-[11px] text-stone"
    >
      点击地图或拖动红点选择门店位置
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import L from 'leaflet'
import type { Store, StoreWithDistance } from '../types'

const props = withDefaults(
  defineProps<{
    lat: number
    lng: number
    radiusKm?: number
    stores?: Array<StoreWithDistance | Store>
    mode?: 'consumer' | 'store-picker'
    height?: string
  }>(),
  {
    radiusKm: 5,
    stores: () => [],
    mode: 'consumer',
    height: '540px',
  },
)

const emit = defineEmits<{
  (e: 'update:location', pos: { lat: number; lng: number }): void
}>()

const mapEl = ref<HTMLElement | null>(null)

let map: L.Map | null = null
let userMarker: L.Marker | null = null
let radiusCircle: L.Circle | null = null
let storeLayerGroup: L.LayerGroup | null = null
let resizeObserver: ResizeObserver | null = null

const OSM_URL = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png'

function formatDist(meters: number) {
  return meters >= 1000 ? `${(meters / 1000).toFixed(2)}km` : `${Math.round(meters)}m`
}

function createPinIcon(color: string, size: number, pulse = false) {
  const pulseRing = pulse
    ? `<span style="position:absolute;inset:-6px;border-radius:9999px;border:2px solid ${color};opacity:0.35;"></span>`
    : ''
  return L.divIcon({
    className: '',
    html: `<div style="position:relative;width:${size}px;height:${size}px;border-radius:9999px;background:${color};border:2.5px solid #FFFFFF;box-shadow:0 1px 4px rgba(44,42,39,0.28);">${pulseRing}</div>`,
    iconSize: [size, size],
    iconAnchor: [size / 2, size / 2],
  })
}

function buildStorePopup(store: StoreWithDistance | Store, inRange: boolean) {
  const wrapper = document.createElement('div')
  wrapper.style.cssText = 'font-size:12px;line-height:1.5;color:#2C2A27;'

  const titleEl = document.createElement('div')
  titleEl.style.fontWeight = '600'
  titleEl.textContent = store.name

  const metaEl = document.createElement('div')
  metaEl.style.color = '#7A756D'
  const distText = 'distanceMeters' in store ? `距你 ${formatDist(store.distanceMeters)}` : store.address
  const rangeText = inRange ? '范围内' : '超出范围'
  metaEl.textContent = `${distText} · ${rangeText}`

  wrapper.append(titleEl, metaEl)
  return wrapper
}

function syncOverlays(recenter = false) {
  if (!map || !storeLayerGroup) return

  if (userMarker) {
    userMarker.setLatLng([props.lat, props.lng])
  }
  if (radiusCircle) {
    radiusCircle.setLatLng([props.lat, props.lng])
    radiusCircle.setRadius(props.radiusKm * 1000)
  }

  storeLayerGroup.clearLayers()
  for (const store of props.stores) {
    const isConsumer = props.mode === 'consumer'
    const inRange = 'inRange' in store ? store.inRange : false
    const color = isConsumer ? (inRange ? '#5B7A5E' : '#B8B2A6') : '#B8B2A6'
    const size = isConsumer && inRange ? 13 : 10

    const marker = L.marker([store.lat, store.lng], {
      icon: createPinIcon(color, size),
      interactive: isConsumer,
    })

    if (isConsumer) {
      marker.bindPopup(buildStorePopup(store, inRange))
    }
    marker.addTo(storeLayerGroup)
  }

  if (recenter) {
    map.setView([props.lat, props.lng], map.getZoom(), { animate: true })
  }
}

onMounted(() => {
  if (!mapEl.value) return

  map = L.map(mapEl.value, {
    center: [props.lat, props.lng],
    zoom: 13,
    zoomControl: true,
  })

  L.tileLayer(OSM_URL, {
    maxZoom: 19,
    attribution: '&copy; OpenStreetMap',
  }).addTo(map)

  storeLayerGroup = L.layerGroup().addTo(map)

  if (props.mode === 'consumer') {
    radiusCircle = L.circle([props.lat, props.lng], {
      radius: props.radiusKm * 1000,
      color: '#4A6B82',
      weight: 1.5,
      dashArray: '5, 5',
      fillColor: '#4A6B82',
      fillOpacity: 0.08,
    }).addTo(map)
  }

  userMarker = L.marker([props.lat, props.lng], {
    icon: createPinIcon('#B84A39', 15, true),
    draggable: true,
    zIndexOffset: 500,
  }).addTo(map)

  userMarker.on('dragend', () => {
    if (!userMarker) return
    const pos = userMarker.getLatLng()
    emit('update:location', {
      lat: Number(pos.lat.toFixed(6)),
      lng: Number(pos.lng.toFixed(6)),
    })
  })

  map.on('click', (e: L.LeafletMouseEvent) => {
    emit('update:location', {
      lat: Number(e.latlng.lat.toFixed(6)),
      lng: Number(e.latlng.lng.toFixed(6)),
    })
  })

  syncOverlays(false)

  window.setTimeout(() => {
    map?.invalidateSize()
  }, 150)

  if (typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(() => {
      map?.invalidateSize()
    })
    resizeObserver.observe(mapEl.value)
  }
})

watch(
  () => [props.lat, props.lng, props.radiusKm] as const,
  () => syncOverlays(true),
)

watch(
  () => props.stores,
  () => syncOverlays(false),
  { deep: true },
)

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  resizeObserver = null
  map?.remove()
  map = null
})
</script>
