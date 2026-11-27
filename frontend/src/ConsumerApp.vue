<template>
  <div class="min-h-screen bg-washi text-sumi flex flex-col">
    <header class="sticky top-0 z-40 bg-washi-bar/95 backdrop-blur-sm border-b border-washi-line">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 h-14 flex items-center justify-between gap-4">
        <div class="flex items-center gap-2.5">
          <span class="w-2 h-2 rounded-full bg-akacha inline-block"></span>
          <span class="text-sm sm:text-base font-medium tracking-wide text-sumi">近邻发券</span>
          <span class="hidden sm:inline text-xs text-stone-light">附近 5 公里优惠券</span>
        </div>

        <div class="flex items-center gap-2 text-xs">
          <span class="text-stone">当前用户：</span>
          <select
            v-model="userId"
            class="px-2.5 py-1.5 rounded-md border border-washi-line bg-white text-sumi text-xs focus:outline-none focus:border-stone"
          >
            <option value="user_001">用户 A</option>
            <option value="user_002">用户 B</option>
          </select>
        </div>
      </div>
    </header>

    <main class="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-5">
      <ConsumerView :user-id="userId" />
    </main>

    <ToastContainer />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import ConsumerView from './views/ConsumerView.vue'
import ToastContainer from './components/ToastContainer.vue'

const userId = ref('user_001')
</script>
