<template>
  <div class="fixed bottom-6 left-1/2 -translate-x-1/2 z-[1200] flex flex-col items-center gap-2 pointer-events-none">
    <div
      v-for="item in toasts"
      :key="item.id"
      class="px-4 py-2 rounded-full text-xs tracking-wide border shadow-sm transition-all pointer-events-auto"
      :class="
        item.type === 'error'
          ? 'bg-akacha text-white border-akacha'
          : item.type === 'success'
            ? 'bg-sumi text-white border-sumi'
            : 'bg-white text-sumi border-washi-line'
      "
    >
      {{ item.text }}
    </div>
  </div>
</template>

<script setup lang="ts">
import { useToast } from '../composables/useToast'

const { toasts } = useToast()
</script>
