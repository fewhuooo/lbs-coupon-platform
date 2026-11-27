<template>
  <div class="min-h-screen bg-washi text-sumi flex flex-col">
    <header class="sticky top-0 z-40 bg-washi-bar/95 backdrop-blur-sm border-b border-washi-line">
      <div class="max-w-6xl mx-auto px-4 sm:px-6 h-14 flex items-center justify-between gap-4">
        <div class="flex items-center gap-2.5">
          <span class="w-2 h-2 rounded-full bg-akacha inline-block"></span>
          <span class="text-sm sm:text-base font-medium tracking-wide text-sumi">优惠券管理后台</span>
          <span class="text-xs text-stone-light">优惠券、门店与商品管理</span>
        </div>
        <span class="text-xs text-stone">管理后台</span>
      </div>
    </header>

    <main class="flex-1 max-w-6xl w-full mx-auto px-4 sm:px-6 py-6">
      <AdminView />
    </main>

    <ToastContainer />
  </div>
</template>

<script setup lang="ts">
import AdminView from './views/AdminView.vue'
import ToastContainer from './components/ToastContainer.vue'
</script>
