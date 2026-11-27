<template>
  <div class="space-y-5">
    <!-- Quiet Horizontal Summary Strip -->
    <section class="grid grid-cols-2 sm:grid-cols-4 gap-3">
      <div class="bg-white border border-washi-line rounded-xl px-4 py-3.5">
        <div class="text-xs text-stone">上架优惠券</div>
        <div class="mt-1 text-xl font-medium text-sumi tabular-nums">
          {{ stats?.activeCoupons ?? 0 }}
          <span class="text-xs font-normal text-stone-light">/ {{ stats?.totalCoupons ?? 0 }}</span>
        </div>
      </div>
      <div class="bg-white border border-washi-line rounded-xl px-4 py-3.5">
        <div class="text-xs text-stone">营业门店</div>
        <div class="mt-1 text-xl font-medium text-sumi tabular-nums">
          {{ stats?.activeStores ?? 0 }}
          <span class="text-xs font-normal text-stone-light">/ {{ stats?.totalStores ?? 0 }}</span>
        </div>
      </div>
      <div class="bg-white border border-washi-line rounded-xl px-4 py-3.5">
        <div class="text-xs text-stone">在售商品</div>
        <div class="mt-1 text-xl font-medium text-sumi tabular-nums">
          {{ stats?.activeProducts ?? 0 }}
          <span class="text-xs font-normal text-stone-light">/ {{ stats?.totalProducts ?? 0 }}</span>
        </div>
      </div>
      <div class="bg-white border border-washi-line rounded-xl px-4 py-3.5">
        <div class="text-xs text-stone">累计领券 / 已核销</div>
        <div class="mt-1 text-xl font-medium text-sumi tabular-nums">
          {{ stats?.totalClaimed ?? 0 }}
          <span class="text-xs font-normal text-stone-light">/ {{ stats?.totalUsed ?? 0 }}</span>
        </div>
      </div>
    </section>

    <!-- Main Management Card -->
    <section class="bg-white border border-washi-line rounded-xl overflow-hidden">
      <!-- Underline Sub-tabs -->
      <div class="px-5 border-b border-washi-line bg-washi-bar flex flex-wrap items-center justify-between gap-3">
        <div class="flex items-center gap-6">
          <button
            v-for="tab in tabs"
            :key="tab.key"
            type="button"
            class="py-3.5 text-sm border-b-2 transition"
            :class="
              activeTab === tab.key
                ? 'border-akacha text-sumi font-medium'
                : 'border-transparent text-stone hover:text-sumi'
            "
            @click="switchTab(tab.key)"
          >
            {{ tab.label }}
          </button>
        </div>

        <button
          type="button"
          class="text-xs text-stone hover:text-sumi inline-flex items-center gap-1 py-2"
          @click="refreshAll"
        >
          <RefreshCw class="w-3.5 h-3.5" />
          刷新
        </button>
      </div>

      <!-- TAB 1: COUPONS -->
      <div v-if="activeTab === 'coupons'" class="p-5 space-y-4">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div class="flex flex-wrap items-center gap-2">
            <input
              v-model="couponKeyword"
              type="text"
              placeholder="搜索优惠券名称..."
              class="w-52 px-3 py-1.5 rounded-lg border border-washi-line bg-washi-bar text-xs focus:outline-none focus:border-stone"
              @keyup.enter="loadCoupons"
            />
            <select
              v-model="couponStatusFilter"
              class="px-3 py-1.5 rounded-lg border border-washi-line bg-washi-bar text-xs focus:outline-none"
              @change="loadCoupons"
            >
              <option value="">全部状态</option>
              <option value="ACTIVE">已上架</option>
              <option value="INACTIVE">已下架</option>
            </select>
            <button
              type="button"
              class="px-3 py-1.5 rounded-lg border border-washi-line text-xs text-stone hover:text-sumi"
              @click="loadCoupons"
            >
              查询
            </button>
          </div>

          <button
            type="button"
            class="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg bg-akacha hover:bg-akacha-hover text-white text-xs transition"
            @click="openCouponModal()"
          >
            <Plus class="w-3.5 h-3.5" />
            新建优惠券
          </button>
        </div>

        <div class="overflow-x-auto border border-washi-line rounded-lg">
          <table class="w-full text-left text-xs">
            <thead class="bg-washi-bar text-stone border-b border-washi-line">
              <tr>
                <th class="px-4 py-3 font-medium">优惠券名称</th>
                <th class="px-4 py-3 font-medium">规则</th>
                <th class="px-4 py-3 font-medium">库存 / 限领</th>
                <th class="px-4 py-3 font-medium">可用门店</th>
                <th class="px-4 py-3 font-medium">可用商品</th>
                <th class="px-4 py-3 font-medium">有效期</th>
                <th class="px-4 py-3 font-medium">状态</th>
                <th class="px-4 py-3 font-medium text-right">操作</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-washi-line">
              <tr v-for="c in coupons" :key="c.id" class="hover:bg-washi-bar/50">
                <td class="px-4 py-3 min-w-[180px]">
                  <div class="font-medium text-sumi">{{ c.title }}</div>
                  <div class="text-[11px] text-stone-light truncate max-w-[220px]">
                    {{ c.description || '—' }}
                  </div>
                </td>
                <td class="px-4 py-3 whitespace-nowrap text-akacha font-medium tabular-nums">
                  {{ formatRule(c.couponType, c.thresholdAmount, c.discountValue) }}
                </td>
                <td class="px-4 py-3 whitespace-nowrap tabular-nums text-stone">
                  <div>余 {{ c.remainingStock }} / {{ c.totalStock }}</div>
                  <div class="text-[11px] text-stone-light">限领 {{ c.perUserLimit }} 张 · 已领 {{ c.claimedCount }}</div>
                </td>
                <td class="px-4 py-3 min-w-[150px]">
                  <span v-if="c.storeScope === 'ALL'" class="px-2 py-0.5 rounded bg-matcha-soft text-matcha text-[11px]">
                    全部营业门店
                  </span>
                  <div v-else class="flex flex-wrap gap-1 max-w-[220px]">
                    <span
                      v-for="s in c.stores.slice(0, 3)"
                      :key="s.id"
                      class="px-1.5 py-0.5 rounded bg-washi text-sumi text-[11px]"
                    >
                      {{ s.name }}
                    </span>
                    <span v-if="c.stores.length > 3" class="text-[11px] text-stone">
                      +{{ c.stores.length - 3 }}
                    </span>
                  </div>
                </td>
                <td class="px-4 py-3 min-w-[150px]">
                  <span v-if="c.productScope === 'ALL'" class="px-2 py-0.5 rounded bg-washi text-stone text-[11px]">
                    全部在售商品
                  </span>
                  <div v-else class="flex flex-wrap gap-1 max-w-[220px]">
                    <span
                      v-for="p in c.products.slice(0, 3)"
                      :key="p.id"
                      class="px-1.5 py-0.5 rounded bg-washi text-sumi text-[11px]"
                    >
                      {{ p.name }}
                    </span>
                    <span v-if="c.products.length > 3" class="text-[11px] text-stone">
                      +{{ c.products.length - 3 }}
                    </span>
                  </div>
                </td>
                <td class="px-4 py-3 whitespace-nowrap text-[11px] text-stone tabular-nums">
                  <div>{{ c.startTime.slice(0, 10) }}</div>
                  <div>{{ c.endTime.slice(0, 10) }}</div>
                </td>
                <td class="px-4 py-3 whitespace-nowrap">
                  <button
                    type="button"
                    class="px-2.5 py-0.5 rounded-full text-[11px] border transition disabled:opacity-50 disabled:cursor-not-allowed"
                    :class="
                      c.status === 'ACTIVE'
                        ? 'bg-matcha-soft border-matcha/30 text-matcha'
                        : 'bg-washi border-washi-line text-stone-light'
                    "
                    :disabled="busyCouponIds.has(c.id)"
                    @click="toggleCouponStatus(c)"
                  >
                    {{ c.status === 'ACTIVE' ? '已上架' : '已下架' }}
                  </button>
                </td>
                <td class="px-4 py-3 whitespace-nowrap text-right space-x-2">
                  <button type="button" class="text-sumi hover:text-akacha" @click="openCouponModal(c)">
                    编辑
                  </button>
                  <button
                    type="button"
                    class="text-stone-light hover:text-akacha disabled:opacity-40 disabled:cursor-not-allowed"
                    :disabled="busyCouponIds.has(c.id)"
                    @click="removeCoupon(c)"
                  >
                    删除
                  </button>
                </td>
              </tr>
              <tr v-if="coupons.length === 0">
                <td colspan="8" class="px-4 py-10 text-center text-stone">暂无匹配的优惠券数据</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: STORES -->
      <div v-else-if="activeTab === 'stores'" class="p-5 space-y-4">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div class="flex flex-wrap items-center gap-2">
            <input
              v-model="storeKeyword"
              type="text"
              placeholder="搜索门店名称或地址..."
              class="w-52 px-3 py-1.5 rounded-lg border border-washi-line bg-washi-bar text-xs focus:outline-none focus:border-stone"
              @keyup.enter="loadStores"
            />
            <select
              v-model="storeStatusFilter"
              class="px-3 py-1.5 rounded-lg border border-washi-line bg-washi-bar text-xs focus:outline-none"
              @change="loadStores"
            >
              <option value="">全部状态</option>
              <option value="ACTIVE">营业中</option>
              <option value="INACTIVE">已停业</option>
            </select>
            <button
              type="button"
              class="px-3 py-1.5 rounded-lg border border-washi-line text-xs text-stone hover:text-sumi"
              @click="loadStores"
            >
              查询
            </button>
          </div>

          <button
            type="button"
            class="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg bg-akacha hover:bg-akacha-hover text-white text-xs transition"
            @click="openStoreModal()"
          >
            <Plus class="w-3.5 h-3.5" />
            新增门店
          </button>
        </div>

        <div class="overflow-x-auto border border-washi-line rounded-lg">
          <table class="w-full text-left text-xs">
            <thead class="bg-washi-bar text-stone border-b border-washi-line">
              <tr>
                <th class="px-4 py-3 font-medium">门店名称</th>
                <th class="px-4 py-3 font-medium">城市</th>
                <th class="px-4 py-3 font-medium">门店地址</th>
                <th class="px-4 py-3 font-medium">经纬度坐标</th>
                <th class="px-4 py-3 font-medium">营业状态</th>
                <th class="px-4 py-3 font-medium text-right">操作</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-washi-line">
              <tr v-for="s in stores" :key="s.id" class="hover:bg-washi-bar/50">
                <td class="px-4 py-3 font-medium text-sumi whitespace-nowrap">{{ s.name }}</td>
                <td class="px-4 py-3 text-stone whitespace-nowrap">{{ s.city }}</td>
                <td class="px-4 py-3 text-stone">{{ s.address }}</td>
                <td class="px-4 py-3 text-stone tabular-nums whitespace-nowrap">
                  {{ s.lat.toFixed(4) }}, {{ s.lng.toFixed(4) }}
                </td>
                <td class="px-4 py-3 whitespace-nowrap">
                  <button
                    type="button"
                    class="px-2.5 py-0.5 rounded-full text-[11px] border transition disabled:opacity-50 disabled:cursor-not-allowed"
                    :class="
                      s.status === 'ACTIVE'
                        ? 'bg-matcha-soft border-matcha/30 text-matcha'
                        : 'bg-washi border-washi-line text-stone-light'
                    "
                    :disabled="busyStoreIds.has(s.id)"
                    @click="toggleStoreStatus(s)"
                  >
                    {{ s.status === 'ACTIVE' ? '营业中' : '已停业' }}
                  </button>
                </td>
                <td class="px-4 py-3 whitespace-nowrap text-right space-x-2">
                  <button type="button" class="text-sumi hover:text-akacha" @click="openStoreModal(s)">
                    编辑
                  </button>
                  <button
                    type="button"
                    class="text-stone-light hover:text-akacha disabled:opacity-40 disabled:cursor-not-allowed"
                    :disabled="busyStoreIds.has(s.id)"
                    @click="removeStore(s)"
                  >
                    删除
                  </button>
                </td>
              </tr>
              <tr v-if="stores.length === 0">
                <td colspan="6" class="px-4 py-10 text-center text-stone">暂无门店数据</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 3: PRODUCTS -->
      <div v-else-if="activeTab === 'products'" class="p-5 space-y-4">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div class="flex flex-wrap items-center gap-2">
            <input
              v-model="productKeyword"
              type="text"
              placeholder="搜索商品名称、SKU或分类..."
              class="w-56 px-3 py-1.5 rounded-lg border border-washi-line bg-washi-bar text-xs focus:outline-none focus:border-stone"
              @keyup.enter="loadProducts"
            />
            <select
              v-model="productStatusFilter"
              class="px-3 py-1.5 rounded-lg border border-washi-line bg-washi-bar text-xs focus:outline-none"
              @change="loadProducts"
            >
              <option value="">全部状态</option>
              <option value="ACTIVE">在售</option>
              <option value="INACTIVE">下架</option>
            </select>
            <button
              type="button"
              class="px-3 py-1.5 rounded-lg border border-washi-line text-xs text-stone hover:text-sumi"
              @click="loadProducts"
            >
              查询
            </button>
          </div>

          <button
            type="button"
            class="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg bg-akacha hover:bg-akacha-hover text-white text-xs transition"
            @click="openProductModal()"
          >
            <Plus class="w-3.5 h-3.5" />
            新增商品
          </button>
        </div>

        <div class="overflow-x-auto border border-washi-line rounded-lg">
          <table class="w-full text-left text-xs">
            <thead class="bg-washi-bar text-stone border-b border-washi-line">
              <tr>
                <th class="px-4 py-3 font-medium">商品名称</th>
                <th class="px-4 py-3 font-medium">SKU 编码</th>
                <th class="px-4 py-3 font-medium">商品分类</th>
                <th class="px-4 py-3 font-medium">售价</th>
                <th class="px-4 py-3 font-medium">状态</th>
                <th class="px-4 py-3 font-medium text-right">操作</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-washi-line">
              <tr v-for="p in products" :key="p.id" class="hover:bg-washi-bar/50">
                <td class="px-4 py-3 font-medium text-sumi">{{ p.name }}</td>
                <td class="px-4 py-3 text-stone tabular-nums">{{ p.sku }}</td>
                <td class="px-4 py-3 text-stone">{{ p.category }}</td>
                <td class="px-4 py-3 text-sumi tabular-nums">¥{{ p.price.toFixed(2) }}</td>
                <td class="px-4 py-3 whitespace-nowrap">
                  <button
                    type="button"
                    class="px-2.5 py-0.5 rounded-full text-[11px] border transition disabled:opacity-50 disabled:cursor-not-allowed"
                    :class="
                      p.status === 'ACTIVE'
                        ? 'bg-matcha-soft border-matcha/30 text-matcha'
                        : 'bg-washi border-washi-line text-stone-light'
                    "
                    :disabled="busyProductIds.has(p.id)"
                    @click="toggleProductStatus(p)"
                  >
                    {{ p.status === 'ACTIVE' ? '在售' : '已下架' }}
                  </button>
                </td>
                <td class="px-4 py-3 whitespace-nowrap text-right space-x-2">
                  <button type="button" class="text-sumi hover:text-akacha" @click="openProductModal(p)">
                    编辑
                  </button>
                  <button
                    type="button"
                    class="text-stone-light hover:text-akacha disabled:opacity-40 disabled:cursor-not-allowed"
                    :disabled="busyProductIds.has(p.id)"
                    @click="removeProduct(p)"
                  >
                    删除
                  </button>
                </td>
              </tr>
              <tr v-if="products.length === 0">
                <td colspan="6" class="px-4 py-10 text-center text-stone">暂无商品数据</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 4: CLAIM RECORDS -->
      <div v-else class="p-5 space-y-4">
        <div class="overflow-x-auto border border-washi-line rounded-lg">
          <table class="w-full text-left text-xs">
            <thead class="bg-washi-bar text-stone border-b border-washi-line">
              <tr>
                <th class="px-4 py-3 font-medium">用户 ID</th>
                <th class="px-4 py-3 font-medium">优惠券</th>
                <th class="px-4 py-3 font-medium">领取门店</th>
                <th class="px-4 py-3 font-medium">领取距离</th>
                <th class="px-4 py-3 font-medium">状态</th>
                <th class="px-4 py-3 font-medium">领取时间</th>
                <th class="px-4 py-3 font-medium">核销时间</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-washi-line">
              <tr v-for="r in claimRecords" :key="r.id" class="hover:bg-washi-bar/50">
                <td class="px-4 py-3 font-medium text-sumi">{{ r.userId }}</td>
                <td class="px-4 py-3 text-sumi">{{ r.couponTitle }}</td>
                <td class="px-4 py-3 text-stone">{{ r.matchedStoreName }}</td>
                <td class="px-4 py-3 text-matcha tabular-nums">{{ formatDistance(r.matchedDistanceMeters) }}</td>
                <td class="px-4 py-3">
                  <span
                    class="px-2 py-0.5 rounded text-[11px]"
                    :class="r.status === 'UNUSED' ? 'bg-matcha-soft text-matcha' : 'bg-washi text-stone-light'"
                  >
                    {{ r.status === 'UNUSED' ? '未使用' : '已核销' }}
                  </span>
                </td>
                <td class="px-4 py-3 text-stone tabular-nums">{{ r.claimedAt }}</td>
                <td class="px-4 py-3 text-stone-light tabular-nums">{{ r.usedAt || '—' }}</td>
              </tr>
              <tr v-if="claimRecords.length === 0">
                <td colspan="7" class="px-4 py-10 text-center text-stone">暂无领券记录</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <!-- MODAL: COUPON CREATE / EDIT -->
    <div
      v-if="showCouponModal"
      class="fixed inset-0 z-[1000] bg-sumi/30 backdrop-blur-[1px] flex items-center justify-center p-4"
      @click.self="showCouponModal = false"
    >
      <div class="bg-white border border-washi-line rounded-xl max-w-2xl w-full max-h-[90vh] flex flex-col overflow-hidden">
        <div class="px-5 py-3.5 bg-washi-bar border-b border-washi-line flex items-center justify-between">
          <h3 class="text-sm font-medium text-sumi">
            {{ editingCouponId ? '编辑优惠券' : '新建优惠券' }}
          </h3>
          <button type="button" class="text-stone hover:text-sumi" @click="showCouponModal = false">
            <X class="w-4 h-4" />
          </button>
        </div>

        <form class="p-5 overflow-y-auto space-y-4 text-xs" @submit.prevent="submitCoupon">
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block text-stone mb-1">优惠券名称 *</label>
              <input
                v-model="couponForm.title"
                type="text"
                required
                placeholder="例如：午后咖啡满40减12"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none focus:border-stone"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">优惠券说明</label>
              <input
                v-model="couponForm.description"
                type="text"
                placeholder="简短使用说明"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none focus:border-stone"
              />
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label class="block text-stone mb-1">优惠类型 *</label>
              <select
                v-model="couponForm.couponType"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
              >
                <option value="FULL_REDUCTION">满减券</option>
                <option value="CASH">立减券</option>
                <option value="DISCOUNT">折扣券</option>
              </select>
            </div>
            <div>
              <label class="block text-stone mb-1">使用门槛 (元，0为无门槛)</label>
              <input
                v-model.number="couponForm.thresholdAmount"
                type="number"
                step="0.01"
                min="0"
                required
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">
                {{ couponForm.couponType === 'DISCOUNT' ? '折扣率 (如 8.5 表示85折) *' : '减免金额 (元) *' }}
              </label>
              <input
                v-model.number="couponForm.discountValue"
                type="number"
                step="0.1"
                min="0.1"
                required
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label class="block text-stone mb-1">发放总量 *</label>
              <input
                v-model.number="couponForm.totalStock"
                type="number"
                min="1"
                required
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
            <div v-if="editingCouponId">
              <label class="block text-stone mb-1">剩余数量 *</label>
              <input
                v-model.number="couponForm.remainingStock"
                type="number"
                min="0"
                :max="couponForm.totalStock"
                required
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">每人限领 (张) *</label>
              <input
                v-model.number="couponForm.perUserLimit"
                type="number"
                min="1"
                required
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label class="block text-stone mb-1">生效时间 *</label>
              <input
                v-model="couponForm.startTime"
                type="text"
                required
                placeholder="YYYY-MM-DD HH:mm:ss"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">失效时间 *</label>
              <input
                v-model="couponForm.endTime"
                type="text"
                required
                placeholder="YYYY-MM-DD HH:mm:ss"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">状态</label>
              <select
                v-model="couponForm.status"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
              >
                <option value="ACTIVE">上架</option>
                <option value="INACTIVE">下架</option>
              </select>
            </div>
          </div>

          <!-- Store Scope Selection -->
          <div class="p-3.5 rounded-lg border border-washi-line bg-washi-bar/50 space-y-2.5">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <span class="font-medium text-sumi">可用门店</span>
              <div class="flex items-center gap-4">
                <label class="inline-flex items-center gap-1.5 cursor-pointer">
                  <input v-model="couponForm.storeScope" type="radio" value="ALL" class="accent-akacha" />
                  <span>全部门店</span>
                </label>
                <label class="inline-flex items-center gap-1.5 cursor-pointer">
                  <input v-model="couponForm.storeScope" type="radio" value="SELECTED" class="accent-akacha" />
                  <span>指定门店 ({{ couponForm.storeIds.length }})</span>
                </label>
              </div>
            </div>

            <div v-if="couponForm.storeScope === 'SELECTED'" class="space-y-2">
              <input
                v-model="storePickerFilter"
                type="text"
                placeholder="筛选门店..."
                class="w-full px-2.5 py-1.5 rounded border border-washi-line bg-white focus:outline-none"
              />
              <div class="max-h-36 overflow-y-auto grid grid-cols-1 sm:grid-cols-2 gap-1.5">
                <label
                  v-for="s in filteredStoresForPicker"
                  :key="s.id"
                  class="flex items-center justify-between gap-2 px-2.5 py-1.5 rounded border border-washi-line bg-white cursor-pointer hover:border-stone/40"
                >
                  <span class="inline-flex items-center gap-2 min-w-0">
                    <input
                      v-model="couponForm.storeIds"
                      type="checkbox"
                      :value="s.id"
                      class="accent-akacha shrink-0"
                    />
                    <span class="truncate text-sumi">{{ s.name }}</span>
                  </span>
                  <span
                    class="text-[10px] shrink-0"
                    :class="s.status === 'ACTIVE' ? 'text-matcha' : 'text-stone-light'"
                  >
                    {{ s.status === 'ACTIVE' ? '营业' : '停业' }}
                  </span>
                </label>
              </div>
            </div>
          </div>

          <!-- Product Scope Selection -->
          <div class="p-3.5 rounded-lg border border-washi-line bg-washi-bar/50 space-y-2.5">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <span class="font-medium text-sumi">可用商品</span>
              <div class="flex items-center gap-4">
                <label class="inline-flex items-center gap-1.5 cursor-pointer">
                  <input v-model="couponForm.productScope" type="radio" value="ALL" class="accent-akacha" />
                  <span>全部商品</span>
                </label>
                <label class="inline-flex items-center gap-1.5 cursor-pointer">
                  <input v-model="couponForm.productScope" type="radio" value="SELECTED" class="accent-akacha" />
                  <span>指定商品 ({{ couponForm.productIds.length }})</span>
                </label>
              </div>
            </div>

            <div v-if="couponForm.productScope === 'SELECTED'" class="space-y-2">
              <input
                v-model="productPickerFilter"
                type="text"
                placeholder="筛选商品名称或分类..."
                class="w-full px-2.5 py-1.5 rounded border border-washi-line bg-white focus:outline-none"
              />
              <div class="max-h-36 overflow-y-auto grid grid-cols-1 sm:grid-cols-2 gap-1.5">
                <label
                  v-for="p in filteredProductsForPicker"
                  :key="p.id"
                  class="flex items-center justify-between gap-2 px-2.5 py-1.5 rounded border border-washi-line bg-white cursor-pointer hover:border-stone/40"
                >
                  <span class="inline-flex items-center gap-2 min-w-0">
                    <input
                      v-model="couponForm.productIds"
                      type="checkbox"
                      :value="p.id"
                      class="accent-akacha shrink-0"
                    />
                    <span class="truncate text-sumi">{{ p.name }}</span>
                  </span>
                  <span class="text-[11px] text-stone shrink-0 tabular-nums">¥{{ p.price }}</span>
                </label>
              </div>
            </div>
          </div>

          <div class="pt-2 flex items-center justify-end gap-2">
            <button
              type="button"
              class="px-4 py-1.5 rounded-lg border border-washi-line text-stone hover:text-sumi"
              @click="showCouponModal = false"
            >
              取消
            </button>
            <button
              type="submit"
              class="px-4 py-1.5 rounded-lg bg-akacha hover:bg-akacha-hover text-white transition"
              :disabled="submitting"
            >
              {{ submitting ? '保存中...' : '保存优惠券' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL: STORE CREATE / EDIT -->
    <div
      v-if="showStoreModal"
      class="fixed inset-0 z-[1000] bg-sumi/30 backdrop-blur-[1px] flex items-center justify-center p-4"
      @click.self="showStoreModal = false"
    >
      <div class="bg-white border border-washi-line rounded-xl max-w-xl w-full max-h-[90vh] flex flex-col overflow-hidden">
        <div class="px-5 py-3.5 bg-washi-bar border-b border-washi-line flex items-center justify-between">
          <h3 class="text-sm font-medium text-sumi">{{ editingStoreId ? '编辑门店' : '新增门店' }}</h3>
          <button type="button" class="text-stone hover:text-sumi" @click="showStoreModal = false">
            <X class="w-4 h-4" />
          </button>
        </div>

        <form class="p-5 overflow-y-auto space-y-4 text-xs" @submit.prevent="submitStore">
          <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div class="sm:col-span-2">
              <label class="block text-stone mb-1">门店名称 *</label>
              <input
                v-model="storeForm.name"
                type="text"
                required
                placeholder="例如：珠江新城店"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">城市</label>
              <input
                v-model="storeForm.city"
                type="text"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
              />
            </div>
          </div>

          <div>
            <label class="block text-stone mb-1">门店地址 *</label>
            <input
              v-model="storeForm.address"
              type="text"
              required
              placeholder="详细街道与门牌号"
              class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
            />
          </div>

          <div class="grid grid-cols-3 gap-3">
            <div>
              <label class="block text-stone mb-1">纬度 *</label>
              <input
                v-model.number="storeForm.lat"
                type="number"
                step="0.000001"
                required
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">经度 *</label>
              <input
                v-model.number="storeForm.lng"
                type="number"
                step="0.000001"
                required
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">营业状态</label>
              <select
                v-model="storeForm.status"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
              >
                <option value="ACTIVE">营业中</option>
                <option value="INACTIVE">已停业</option>
              </select>
            </div>
          </div>

          <LbsMapPicker
            mode="store-picker"
            :lat="storeForm.lat"
            :lng="storeForm.lng"
            :stores="pickerStores"
            height="280px"
            @update:location="onStoreMapPick"
          />

          <div class="pt-2 flex items-center justify-end gap-2">
            <button
              type="button"
              class="px-4 py-1.5 rounded-lg border border-washi-line text-stone hover:text-sumi"
              @click="showStoreModal = false"
            >
              取消
            </button>
            <button
              type="submit"
              class="px-4 py-1.5 rounded-lg bg-akacha hover:bg-akacha-hover text-white transition"
              :disabled="submitting"
            >
              {{ submitting ? '保存中...' : '保存门店' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL: PRODUCT CREATE / EDIT -->
    <div
      v-if="showProductModal"
      class="fixed inset-0 z-[1000] bg-sumi/30 backdrop-blur-[1px] flex items-center justify-center p-4"
      @click.self="showProductModal = false"
    >
      <div class="bg-white border border-washi-line rounded-xl max-w-md w-full overflow-hidden">
        <div class="px-5 py-3.5 bg-washi-bar border-b border-washi-line flex items-center justify-between">
          <h3 class="text-sm font-medium text-sumi">{{ editingProductId ? '编辑商品' : '新增商品' }}</h3>
          <button type="button" class="text-stone hover:text-sumi" @click="showProductModal = false">
            <X class="w-4 h-4" />
          </button>
        </div>

        <form class="p-5 space-y-4 text-xs" @submit.prevent="submitProduct">
          <div>
            <label class="block text-stone mb-1">商品名称 *</label>
            <input
              v-model="productForm.name"
              type="text"
              required
              placeholder="例如：手打鸭屎香柠檬茶"
              class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
            />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-stone mb-1">SKU 编码 *</label>
              <input
                v-model="productForm.sku"
                type="text"
                required
                placeholder="例如：SKU-GZ09"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">分类 *</label>
              <input
                v-model="productForm.category"
                type="text"
                required
                list="product-categories"
                placeholder="例如：广式茶饮"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
              />
              <datalist id="product-categories">
                <option value="广式茶饮" />
                <option value="精品咖啡" />
                <option value="广式烘焙" />
                <option value="糖水甜品" />
                <option value="轻食简餐" />
                <option value="组合套餐" />
                <option value="文创周边" />
              </datalist>
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-stone mb-1">售价 (元) *</label>
              <input
                v-model.number="productForm.price"
                type="number"
                step="0.01"
                min="0.01"
                required
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar tabular-nums focus:outline-none"
              />
            </div>
            <div>
              <label class="block text-stone mb-1">在售状态</label>
              <select
                v-model="productForm.status"
                class="w-full px-3 py-2 rounded-lg border border-washi-line bg-washi-bar focus:outline-none"
              >
                <option value="ACTIVE">在售</option>
                <option value="INACTIVE">下架</option>
              </select>
            </div>
          </div>

          <div class="pt-2 flex items-center justify-end gap-2">
            <button
              type="button"
              class="px-4 py-1.5 rounded-lg border border-washi-line text-stone hover:text-sumi"
              @click="showProductModal = false"
            >
              取消
            </button>
            <button
              type="submit"
              class="px-4 py-1.5 rounded-lg bg-akacha hover:bg-akacha-hover text-white transition"
              :disabled="submitting"
            >
              {{ submitting ? '保存中...' : '保存商品' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch, type Ref } from 'vue'
import { Plus, RefreshCw, X } from 'lucide-vue-next'
import LbsMapPicker from '../components/LbsMapPicker.vue'
import { adminApi } from '../api/admin'
import { ApiError } from '../api/http'
import { useToast } from '../composables/useToast'
import type {
  CouponAdmin,
  CouponSavePayload,
  CouponType,
  DashboardStats,
  EntityStatus,
  Product,
  ProductSavePayload,
  Store,
  StoreSavePayload,
  UserCoupon,
} from '../types'

type AdminTab = 'coupons' | 'stores' | 'products' | 'records'

const tabs: Array<{ key: AdminTab; label: string }> = [
  { key: 'coupons', label: '优惠券管理' },
  { key: 'stores', label: '门店管理' },
  { key: 'products', label: '商品管理' },
  { key: 'records', label: '领券记录' },
]

const toast = useToast()
const activeTab = ref<AdminTab>('coupons')
const submitting = ref(false)
const busyCouponIds = ref<Set<number>>(new Set())
const busyStoreIds = ref<Set<number>>(new Set())
const busyProductIds = ref<Set<number>>(new Set())

let couponLoadSeq = 0
let storeLoadSeq = 0
let productLoadSeq = 0
let recordLoadSeq = 0

async function withBusyId<T>(target: Ref<Set<number>>, id: number, fn: () => Promise<T>): Promise<T | undefined> {
  if (target.value.has(id)) return undefined
  const next = new Set(target.value)
  next.add(id)
  target.value = next
  try {
    return await fn()
  } finally {
    const done = new Set(target.value)
    done.delete(id)
    target.value = done
  }
}

const stats = ref<DashboardStats | null>(null)
const coupons = ref<CouponAdmin[]>([])
const stores = ref<Store[]>([])
const products = ref<Product[]>([])
const pickerStores = ref<Store[]>([])
const pickerProducts = ref<Product[]>([])
const claimRecords = ref<UserCoupon[]>([])

// Filters
const couponKeyword = ref('')
const couponStatusFilter = ref('')
const storeKeyword = ref('')
const storeStatusFilter = ref('')
const productKeyword = ref('')
const productStatusFilter = ref('')

// Coupon Modal
const showCouponModal = ref(false)
const editingCouponId = ref<number | null>(null)
const storePickerFilter = ref('')
const productPickerFilter = ref('')
let couponModalSeq = 0
let storeModalSeq = 0
const couponForm = reactive<CouponSavePayload>({
  title: '',
  description: '',
  couponType: 'FULL_REDUCTION',
  thresholdAmount: 50,
  discountValue: 15,
  totalStock: 100,
  remainingStock: 100,
  perUserLimit: 1,
  startTime: '',
  endTime: '',
  status: 'ACTIVE',
  storeScope: 'SELECTED',
  productScope: 'SELECTED',
  storeIds: [],
  productIds: [],
  version: undefined,
})

// Store Modal
const showStoreModal = ref(false)
const editingStoreId = ref<number | null>(null)
const storeForm = reactive<StoreSavePayload & { status: EntityStatus }>({
  name: '',
  address: '',
  city: '广州市',
  lat: 23.132,
  lng: 113.3245,
  status: 'ACTIVE',
  version: undefined,
})

// Product Modal
const showProductModal = ref(false)
const editingProductId = ref<number | null>(null)
const productForm = reactive<ProductSavePayload & { status: EntityStatus }>({
  name: '',
  sku: '',
  category: '广式茶饮',
  price: 24,
  status: 'ACTIVE',
  version: undefined,
})

const filteredStoresForPicker = computed(() => {
  const kw = storePickerFilter.value.trim().toLowerCase()
  if (!kw) return pickerStores.value
  return pickerStores.value.filter(
    (s) => s.name.toLowerCase().includes(kw) || s.address.toLowerCase().includes(kw),
  )
})

const filteredProductsForPicker = computed(() => {
  const kw = productPickerFilter.value.trim().toLowerCase()
  if (!kw) return pickerProducts.value
  return pickerProducts.value.filter(
    (p) =>
      p.name.toLowerCase().includes(kw) ||
      p.category.toLowerCase().includes(kw) ||
      p.sku.toLowerCase().includes(kw),
  )
})

function formatDateTime(d: Date) {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function loadDashboard() {
  stats.value = await adminApi.getDashboard()
}

async function loadCoupons() {
  const seq = ++couponLoadSeq
  const res = await adminApi.listCoupons(couponKeyword.value, couponStatusFilter.value)
  if (seq === couponLoadSeq) coupons.value = res
}

async function loadStores() {
  const seq = ++storeLoadSeq
  const res = await adminApi.listStores(storeKeyword.value, storeStatusFilter.value)
  if (seq === storeLoadSeq) stores.value = res
}

async function loadProducts() {
  const seq = ++productLoadSeq
  const res = await adminApi.listProducts(productKeyword.value, productStatusFilter.value)
  if (seq === productLoadSeq) products.value = res
}

async function loadRecords() {
  const seq = ++recordLoadSeq
  const res = await adminApi.getClaimRecords(80)
  if (seq === recordLoadSeq) claimRecords.value = res
}

async function refreshAll() {
  try {
    await Promise.all([loadDashboard(), loadCoupons(), loadStores(), loadProducts(), loadRecords()])
  } catch (err) {
    toast.error((err as Error).message)
  }
}

function switchTab(tab: AdminTab) {
  activeTab.value = tab
  if (tab === 'records') {
    loadRecords().catch((err) => toast.error((err as Error).message))
  }
}

function syncCouponForm(coupon: CouponAdmin) {
  editingCouponId.value = coupon.id
  couponForm.title = coupon.title
  couponForm.description = coupon.description
  couponForm.couponType = coupon.couponType
  couponForm.thresholdAmount = coupon.thresholdAmount
  couponForm.discountValue = coupon.discountValue
  couponForm.totalStock = coupon.totalStock
  couponForm.remainingStock = coupon.remainingStock
  couponForm.perUserLimit = coupon.perUserLimit
  couponForm.startTime = coupon.startTime
  couponForm.endTime = coupon.endTime
  couponForm.status = coupon.status
  couponForm.storeScope = coupon.storeScope
  couponForm.productScope = coupon.productScope
  couponForm.storeIds = [...coupon.storeIds]
  couponForm.productIds = [...coupon.productIds]
  couponForm.version = coupon.version
}

// Coupon Actions
async function openCouponModal(coupon?: CouponAdmin) {
  const modalSeq = ++couponModalSeq
  storePickerFilter.value = ''
  productPickerFilter.value = ''
  try {
    const [allStores, allProducts] = await Promise.all([
      adminApi.listStores(),
      adminApi.listProducts(),
    ])
    if (modalSeq !== couponModalSeq) return
    pickerStores.value = allStores
    pickerProducts.value = allProducts
  } catch (err) {
    if (modalSeq === couponModalSeq) {
      toast.error((err as Error).message)
    }
    return
  }

  if (coupon) {
    syncCouponForm(coupon)
  } else {
    editingCouponId.value = null
    const now = new Date()
    const later = new Date(now.getTime() + 60 * 24 * 3600 * 1000)
    couponForm.title = ''
    couponForm.description = ''
    couponForm.couponType = 'FULL_REDUCTION'
    couponForm.thresholdAmount = 50
    couponForm.discountValue = 15
    couponForm.totalStock = 50
    couponForm.remainingStock = 50
    couponForm.perUserLimit = 1
    couponForm.startTime = formatDateTime(now)
    couponForm.endTime = formatDateTime(later)
    couponForm.status = 'ACTIVE'
    couponForm.storeScope = 'SELECTED'
    couponForm.productScope = 'SELECTED'
    couponForm.storeIds = pickerStores.value.filter((s) => s.status === 'ACTIVE').slice(0, 2).map((s) => s.id)
    couponForm.productIds = pickerProducts.value.filter((p) => p.status === 'ACTIVE').slice(0, 2).map((p) => p.id)
    couponForm.version = undefined
  }
  showCouponModal.value = true
}

async function submitCoupon() {
  submitting.value = true
  try {
    const payload: CouponSavePayload = {
      ...couponForm,
      storeIds: couponForm.storeScope === 'SELECTED' ? couponForm.storeIds : [],
      productIds: couponForm.productScope === 'SELECTED' ? couponForm.productIds : [],
    }
    if (!editingCouponId.value) {
      delete payload.remainingStock
      delete payload.version
      await adminApi.createCoupon(payload)
      toast.success('优惠券创建成功')
    } else {
      await adminApi.updateCoupon(editingCouponId.value, payload)
      toast.success('优惠券更新成功')
    }
    showCouponModal.value = false
    await Promise.all([loadDashboard(), loadCoupons()])
  } catch (err) {
    if (err instanceof ApiError && (err.code === 409 || err.status === 409)) {
      const targetId = editingCouponId.value
      await Promise.all([loadDashboard(), loadCoupons()])
      if (targetId != null) {
        const latest = coupons.value.find((c) => c.id === targetId)
        if (latest) {
          syncCouponForm(latest)
          toast.error('优惠券已被其他操作修改，已为您自动刷新最新数据，请确认后再次保存')
          return
        }
      }
    }
    toast.error((err as Error).message)
  } finally {
    submitting.value = false
  }
}

async function toggleCouponStatus(c: CouponAdmin) {
  await withBusyId(busyCouponIds, c.id, async () => {
    const next: EntityStatus = c.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
    try {
      await adminApi.updateCouponStatus(c.id, next, c.version)
      toast.success(next === 'ACTIVE' ? '已上架' : '已下架')
      await Promise.all([loadDashboard(), loadCoupons()])
    } catch (err) {
      if (err instanceof ApiError && (err.code === 409 || err.status === 409)) {
        await Promise.all([loadDashboard(), loadCoupons()])
      }
      toast.error((err as Error).message)
    }
  })
}

async function removeCoupon(c: CouponAdmin) {
  if (busyCouponIds.value.has(c.id)) return
  if (!window.confirm(`确定删除优惠券「${c.title}」吗？`)) return
  await withBusyId(busyCouponIds, c.id, async () => {
    try {
      await adminApi.deleteCoupon(c.id)
      toast.success('已删除优惠券')
      await Promise.all([loadDashboard(), loadCoupons()])
    } catch (err) {
      toast.error((err as Error).message)
    }
  })
}

function syncStoreForm(store: Store) {
  editingStoreId.value = store.id
  storeForm.name = store.name
  storeForm.address = store.address
  storeForm.city = store.city
  storeForm.lat = store.lat
  storeForm.lng = store.lng
  storeForm.status = store.status
  storeForm.version = store.version
}

// Store Actions
async function openStoreModal(store?: Store) {
  const modalSeq = ++storeModalSeq
  try {
    const latestStores = await adminApi.listStores()
    if (modalSeq !== storeModalSeq) return
    pickerStores.value = latestStores
  } catch {
    if (modalSeq !== storeModalSeq) return
    pickerStores.value = stores.value
  }
  if (store) {
    syncStoreForm(store)
  } else {
    editingStoreId.value = null
    storeForm.name = ''
    storeForm.address = ''
    storeForm.city = '广州市'
    storeForm.lat = 23.132
    storeForm.lng = 113.3245
    storeForm.status = 'ACTIVE'
    storeForm.version = undefined
  }
  showStoreModal.value = true
}

function onStoreMapPick(pos: { lat: number; lng: number }) {
  storeForm.lat = pos.lat
  storeForm.lng = pos.lng
}

async function submitStore() {
  submitting.value = true
  try {
    const payload = { ...storeForm }
    if (!editingStoreId.value) {
      delete payload.version
      await adminApi.createStore(payload)
      toast.success('门店创建成功')
    } else {
      await adminApi.updateStore(editingStoreId.value, payload)
      toast.success('门店更新成功')
    }
    showStoreModal.value = false
    await Promise.all([loadDashboard(), loadStores(), loadCoupons()])
  } catch (err) {
    if (err instanceof ApiError && (err.code === 409 || err.status === 409)) {
      const targetId = editingStoreId.value
      await Promise.all([loadDashboard(), loadStores()])
      if (targetId != null) {
        const latest = stores.value.find((s) => s.id === targetId)
        if (latest) {
          syncStoreForm(latest)
          toast.error('门店已被其他操作修改，已为您自动刷新最新数据，请确认后再次保存')
          return
        }
      }
    }
    toast.error((err as Error).message)
  } finally {
    submitting.value = false
  }
}

async function toggleStoreStatus(s: Store) {
  await withBusyId(busyStoreIds, s.id, async () => {
    const next: EntityStatus = s.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
    try {
      await adminApi.updateStoreStatus(s.id, next, s.version)
      toast.success(next === 'ACTIVE' ? '已设为营业' : '已设为停业')
      await Promise.all([loadDashboard(), loadStores()])
    } catch (err) {
      if (err instanceof ApiError && (err.code === 409 || err.status === 409)) {
        await Promise.all([loadDashboard(), loadStores()])
      }
      toast.error((err as Error).message)
    }
  })
}

async function removeStore(s: Store) {
  if (busyStoreIds.value.has(s.id)) return
  if (!window.confirm(`确定删除门店「${s.name}」吗？`)) return
  await withBusyId(busyStoreIds, s.id, async () => {
    try {
      await adminApi.deleteStore(s.id)
      toast.success('已删除门店')
      await Promise.all([loadDashboard(), loadStores(), loadCoupons()])
    } catch (err) {
      toast.error((err as Error).message)
    }
  })
}

function syncProductForm(product: Product) {
  editingProductId.value = product.id
  productForm.name = product.name
  productForm.sku = product.sku
  productForm.category = product.category
  productForm.price = product.price
  productForm.status = product.status
  productForm.version = product.version
}

// Product Actions
function openProductModal(product?: Product) {
  if (product) {
    syncProductForm(product)
  } else {
    editingProductId.value = null
    productForm.name = ''
    productForm.sku = `SKU-GZ${Math.floor(10 + Math.random() * 89)}`
    productForm.category = '广式茶饮'
    productForm.price = 24
    productForm.status = 'ACTIVE'
    productForm.version = undefined
  }
  showProductModal.value = true
}

async function submitProduct() {
  submitting.value = true
  try {
    const payload = { ...productForm }
    if (!editingProductId.value) {
      delete payload.version
      await adminApi.createProduct(payload)
      toast.success('商品创建成功')
    } else {
      await adminApi.updateProduct(editingProductId.value, payload)
      toast.success('商品更新成功')
    }
    showProductModal.value = false
    await Promise.all([loadDashboard(), loadProducts(), loadCoupons()])
  } catch (err) {
    if (err instanceof ApiError && (err.code === 409 || err.status === 409)) {
      const targetId = editingProductId.value
      await Promise.all([loadDashboard(), loadProducts()])
      if (targetId != null) {
        const latest = products.value.find((p) => p.id === targetId)
        if (latest) {
          syncProductForm(latest)
          toast.error('商品已被其他操作修改，已为您自动刷新最新数据，请确认后再次保存')
          return
        }
      }
    }
    toast.error((err as Error).message)
  } finally {
    submitting.value = false
  }
}

async function toggleProductStatus(p: Product) {
  await withBusyId(busyProductIds, p.id, async () => {
    const next: EntityStatus = p.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
    try {
      await adminApi.updateProductStatus(p.id, next, p.version)
      toast.success(next === 'ACTIVE' ? '商品已上架' : '商品已下架')
      await Promise.all([loadDashboard(), loadProducts()])
    } catch (err) {
      if (err instanceof ApiError && (err.code === 409 || err.status === 409)) {
        await Promise.all([loadDashboard(), loadProducts()])
      }
      toast.error((err as Error).message)
    }
  })
}

async function removeProduct(p: Product) {
  if (busyProductIds.value.has(p.id)) return
  if (!window.confirm(`确定删除商品「${p.name}」吗？`)) return
  await withBusyId(busyProductIds, p.id, async () => {
    try {
      await adminApi.deleteProduct(p.id)
      toast.success('已删除商品')
      await Promise.all([loadDashboard(), loadProducts(), loadCoupons()])
    } catch (err) {
      toast.error((err as Error).message)
    }
  })
}

function formatDistance(meters: number) {
  return meters >= 1000 ? `${(meters / 1000).toFixed(2)}km` : `${Math.round(meters)}m`
}

function formatRule(type: CouponType, threshold: number, value: number) {
  if (type === 'DISCOUNT') {
    return threshold > 0 ? `满${threshold}享${value}折` : `${value}折`
  }
  if (type === 'FULL_REDUCTION') {
    return `满${threshold}减${value}`
  }
  return `立减${value}元`
}

watch(
  () => couponForm.couponType,
  (nextType) => {
    if (!showCouponModal.value) return
    if (nextType === 'CASH') {
      couponForm.thresholdAmount = 0
    } else if (nextType === 'DISCOUNT') {
      if (couponForm.discountValue >= 10 || couponForm.discountValue <= 0) {
        couponForm.discountValue = 8.5
      }
    } else if (nextType === 'FULL_REDUCTION' && couponForm.thresholdAmount <= 0) {
      couponForm.thresholdAmount = 50
    }
  },
)

function onKeydown(e: KeyboardEvent) {
  if (e.key !== 'Escape') return
  if (showCouponModal.value) showCouponModal.value = false
  if (showStoreModal.value) showStoreModal.value = false
  if (showProductModal.value) showProductModal.value = false
}

onMounted(() => {
  window.addEventListener('keydown', onKeydown)
  refreshAll()
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
})
</script>
