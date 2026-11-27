/**
 * Populate realistic Guangzhou (广州) stores, products, and coupons via Admin APIs.
 * SQLite does NOT auto-seed on backend startup; run this script manually when initializing a fresh DB:
 *   node scripts/seed-guangzhou.mjs
 */

const BASE_URL = process.env.API_BASE_URL || 'http://127.0.0.1:8088'

function formatDateTime(date) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

async function api(path, options = {}) {
  const res = await fetch(`${BASE_URL}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })
  const json = await res.json()
  if (!res.ok || json.code !== 0) {
    throw new Error(`${path} failed: ${json?.message || res.status}`)
  }
  return json.data
}

async function main() {
  const existingStores = await api('/api/admin/stores')
  if (existingStores.length > 0) {
    console.log(`数据库已有 ${existingStores.length} 家门店，跳过重复写入。`)
    return
  }

  const storeDefs = [
    { name: '正佳广场旗舰店', address: '天河区天河路228号正佳广场1F', city: '广州市', lat: 23.1323, lng: 113.3279, status: 'ACTIVE' },
    { name: '珠江新城 K11 店', address: '天河区珠江东路6号K11购物艺术中心B1', city: '广州市', lat: 23.1185, lng: 113.3266, status: 'ACTIVE' },
    { name: '东山口洋房店', address: '越秀区恤孤院路9号东山口历史街区', city: '广州市', lat: 23.1242, lng: 113.2948, status: 'ACTIVE' },
    { name: '广州塔广场店', address: '海珠区阅江西路222号广州塔广场1F', city: '广州市', lat: 23.1088, lng: 113.3244, status: 'ACTIVE' },
    { name: '琶洲保利广场店', address: '海珠区新港东路10号保利广场1F', city: '广州市', lat: 23.0995, lng: 113.3645, status: 'ACTIVE' },
    { name: '北京路天河城店', address: '越秀区北京路168号粤海仰忠汇1F', city: '广州市', lat: 23.1240, lng: 113.2682, status: 'ACTIVE' },
    { name: '永庆坊骑楼店', address: '荔湾区恩宁路99号永庆坊二期', city: '广州市', lat: 23.1142, lng: 113.2398, status: 'ACTIVE' },
    { name: '番禺大学城 GOGO 新天地店', address: '番禺区大学城中二横路1号GOGO新天地1F', city: '广州市', lat: 23.0475, lng: 113.3895, status: 'ACTIVE' },
    { name: '太古汇店', address: '天河区天河路383号太古汇M层', city: '广州市', lat: 23.1332, lng: 113.3328, status: 'INACTIVE' },
  ]

  const storeMap = {}
  for (const s of storeDefs) {
    const created = await api('/api/admin/stores', { method: 'POST', body: JSON.stringify(s) })
    storeMap[s.name] = created.id
  }

  const productDefs = [
    { name: '手打鸭屎香柠檬茶', sku: 'SKU-GZ01', category: '广式茶饮', price: 22, status: 'ACTIVE' },
    { name: '冰博克鸳鸯拿铁', sku: 'SKU-GZ02', category: '精品咖啡', price: 28, status: 'ACTIVE' },
    { name: '陈皮红豆沙牛乳', sku: 'SKU-GZ03', category: '广式茶饮', price: 26, status: 'ACTIVE' },
    { name: '冷萃青柠美式', sku: 'SKU-GZ04', category: '精品咖啡', price: 24, status: 'ACTIVE' },
    { name: '现烤冰火菠萝油', sku: 'SKU-BK01', category: '广式烘焙', price: 16, status: 'ACTIVE' },
    { name: '流心咸蛋黄可颂', sku: 'SKU-BK02', category: '广式烘焙', price: 22, status: 'ACTIVE' },
    { name: '顺德双皮奶布丁', sku: 'SKU-BK03', category: '糖水甜品', price: 25, status: 'ACTIVE' },
    { name: '杨枝甘露雪媚娘', sku: 'SKU-BK04', category: '糖水甜品', price: 28, status: 'ACTIVE' },
    { name: '黑松露滑蛋牛肉吐司', sku: 'SKU-FD01', category: '轻食简餐', price: 38, status: 'ACTIVE' },
    { name: '香茅鸡扒藜麦沙拉', sku: 'SKU-FD02', category: '轻食简餐', price: 42, status: 'ACTIVE' },
    { name: '老广午后双人茶点套餐', sku: 'SKU-ST01', category: '组合套餐', price: 88, status: 'ACTIVE' },
    { name: '羊城骑楼限定随行杯', sku: 'SKU-GD01', category: '文创周边', price: 118, status: 'ACTIVE' },
  ]

  const productIds = []
  for (const p of productDefs) {
    const created = await api('/api/admin/products', { method: 'POST', body: JSON.stringify(p) })
    productIds.push(created.id)
  }

  const now = new Date()
  const startTime = formatDateTime(new Date(now.getTime() - 30 * 24 * 3600 * 1000))
  const endTime = formatDateTime(new Date(now.getTime() + 90 * 24 * 3600 * 1000))

  const couponDefs = [
    {
      title: '羊城通用 · 满50减15',
      description: '适用于广州全部营业门店与全品类在售商品',
      couponType: 'FULL_REDUCTION',
      thresholdAmount: 50,
      discountValue: 15,
      totalStock: 100,
      perUserLimit: 2,
      startTime,
      endTime,
      status: 'ACTIVE',
      storeScope: 'ALL',
      productScope: 'ALL',
      storeIds: [],
      productIds: [],
    },
    {
      title: '天河珠江新城专享 · 饮品立减8元',
      description: '天河正佳、珠江新城K11、广州塔、东山口四店饮品通用',
      couponType: 'CASH',
      thresholdAmount: 0,
      discountValue: 8,
      totalStock: 50,
      perUserLimit: 1,
      startTime,
      endTime,
      status: 'ACTIVE',
      storeScope: 'SELECTED',
      productScope: 'SELECTED',
      storeIds: [
        storeMap['正佳广场旗舰店'],
        storeMap['珠江新城 K11 店'],
        storeMap['广州塔广场店'],
        storeMap['东山口洋房店'],
      ],
      productIds: productIds.slice(0, 4),
    },
    {
      title: '老城骑楼漫游 · 烘焙糖水8.5折',
      description: '北京路、永庆坊、东山口门店指定烘焙及糖水适用',
      couponType: 'DISCOUNT',
      thresholdAmount: 30,
      discountValue: 8.5,
      totalStock: 30,
      perUserLimit: 1,
      startTime,
      endTime,
      status: 'ACTIVE',
      storeScope: 'SELECTED',
      productScope: 'SELECTED',
      storeIds: [
        storeMap['北京路天河城店'],
        storeMap['永庆坊骑楼店'],
        storeMap['东山口洋房店'],
      ],
      productIds: productIds.slice(4, 8),
    },
    {
      title: '越秀荔湾限定 · 满80减25',
      description: '北京路天河城店与永庆坊骑楼店全场商品通用',
      couponType: 'FULL_REDUCTION',
      thresholdAmount: 80,
      discountValue: 25,
      totalStock: 40,
      perUserLimit: 1,
      startTime,
      endTime,
      status: 'ACTIVE',
      storeScope: 'SELECTED',
      productScope: 'ALL',
      storeIds: [storeMap['北京路天河城店'], storeMap['永庆坊骑楼店']],
      productIds: [],
    },
    {
      title: '琶洲展商特惠 · 满40减12',
      description: '琶洲保利广场店轻食与茶点套餐专享',
      couponType: 'FULL_REDUCTION',
      thresholdAmount: 40,
      discountValue: 12,
      totalStock: 30,
      perUserLimit: 1,
      startTime,
      endTime,
      status: 'ACTIVE',
      storeScope: 'SELECTED',
      productScope: 'SELECTED',
      storeIds: [storeMap['琶洲保利广场店']],
      productIds: [productIds[8], productIds[9], productIds[10]],
    },
    {
      title: '正佳午后立减10元',
      description: '正佳广场及珠江新城 K11 店通用',
      couponType: 'CASH',
      thresholdAmount: 0,
      discountValue: 10,
      totalStock: 20,
      remainingStock: 0,
      perUserLimit: 1,
      startTime,
      endTime,
      status: 'ACTIVE',
      storeScope: 'SELECTED',
      productScope: 'ALL',
      storeIds: [storeMap['正佳广场旗舰店'], storeMap['珠江新城 K11 店']],
      productIds: [],
    },
    {
      title: '大学城学子专享 · 满30减10',
      description: '番禺大学城 GOGO 新天地店指定茶饮烘焙与周边可用',
      couponType: 'FULL_REDUCTION',
      thresholdAmount: 30,
      discountValue: 10,
      totalStock: 60,
      perUserLimit: 2,
      startTime,
      endTime,
      status: 'ACTIVE',
      storeScope: 'SELECTED',
      productScope: 'SELECTED',
      storeIds: [storeMap['番禺大学城 GOGO 新天地店']],
      productIds: [productIds[0], productIds[4], productIds[10], productIds[11]],
    },
  ]

  for (const c of couponDefs) {
    await api('/api/admin/coupons', { method: 'POST', body: JSON.stringify(c) })
  }

  console.log(`已成功写入广州数据：${storeDefs.length} 家门店、${productDefs.length} 款商品、${couponDefs.length} 张优惠券。`)
}

main().catch((err) => {
  console.error(err)
  process.exit(1)
})
