# 近邻发券 · LBS 5KM 优惠券平台

基于 **Spring Boot 3.4.3 + MyBatis + SQLite + Vue 3 (TypeScript / Tailwind CSS / Leaflet)** 实现的本地可运行 LBS 发券系统。系统前端采用彻底解耦的多页应用（MPA）架构，提供**消费者端**与**后台管理端**两个独立页面入口；后端 SQLite 启动时仅自动初始化表结构（不做自动填充），项目已预置一套覆盖广州各商圈的参考数据脚本。

---

## 一、核心业务与架构设计

### 1.1 两阶段 LBS 门店匹配与去重发券

1. **阶段一 · Bounding Box 外接矩形粗筛**：根据用户坐标 $(\text{lat}, \text{lng})$ 与半径 $R = 5\text{ km}$，计算经纬度外接矩形范围并走 SQLite `(status, lat, lng)` 联合索引快速过滤候选营业门店。
2. **阶段二 · Haversine 球面距离精算**：对候选门店计算球面精确距离（米），严格保留 $\le 5000\text{ m}$ 的营业门店（自动剔除矩形四角超出 5KM 的门店及停业门店），按距离升序排列。
3. **多门店同券去重聚合**：一张优惠券若同时关联了 5KM 内的多家门店，服务端按 `coupon_id` 去重，仅返回 1 张券，展示**距离最近的可用门店 + 精确距离**及“附近共 N 家可用”，点开详情可查看全部命中门店与适用商品清单。
4. **并发与防刷控制**：领券接口在数据库事务中二次校验 5KM 范围与每人限领上限，通过 `UPDATE coupons SET remaining_stock = remaining_stock - 1 WHERE id = ? AND remaining_stock > 0 AND status = 'ACTIVE'` 实现原子扣减，防止超发。
5. **生产级平滑演进**：服务端已抽象 `StoreGeoLocator` 接口（当前本地实现为 `SqliteBoundingBoxGeoLocator`），高并发海量门店场景下可直接新增 `RedisGeoStoreLocator`（基于 Redis `GEOSEARCH`）无缝替换。

### 1.2 数据模型 ER 关系

```mermaid
erDiagram
    STORES ||--o{ COUPON_STORES : "关联"
    COUPONS ||--o{ COUPON_STORES : "可用门店"
    PRODUCTS ||--o{ COUPON_PRODUCTS : "关联"
    COUPONS ||--o{ COUPON_PRODUCTS : "可用商品"
    COUPONS ||--o{ USER_COUPONS : "发放记录"
    STORES ||--o{ USER_COUPONS : "领券命中门店"

    STORES {
        int id PK
        text name
        text address
        real lat
        real lng
        text status
    }
    PRODUCTS {
        int id PK
        text name
        text sku
        text category
        real price
        text status
    }
    COUPONS {
        int id PK
        text title
        text coupon_type
        real threshold_amount
        real discount_value
        int total_stock
        int remaining_stock
        int per_user_limit
        text store_scope
        text product_scope
        text status
    }
    USER_COUPONS {
        int id PK
        text user_id
        int coupon_id
        int matched_store_id
        real matched_distance_m
        text status
    }
```

---

## 二、环境要求与本地启动

- **JDK**: 21+
- **Maven**: 3.9+
- **Node.js**: 20+（推荐 `pnpm` 或 `npm`）
- **数据库**: SQLite（位于 `backend/data/lbs_coupon.db`，启动仅建表不做自动填充）

### 1. 启动后端（默认端口 `8088`，可通过 `SERVER_PORT` 覆盖）

```bash
cd backend
mvn spring-boot:run
```

### 2. （可选）导入广州演示数据

若需从空库初始化广州各商圈演示数据（天河正佳、珠江新城 K11、东山口、广州塔、琶洲、北京路、永庆坊、番禺大学城、太古汇停业测试店）：

```bash
node scripts/seed-guangzhou.mjs
```

### 3. 启动前端（默认端口 `5178`，自动代理 `/api` 至 `8088`）

```bash
cd frontend
pnpm install
pnpm dev
```

两个**完全解耦的独立页面**访问地址：
- **消费者端（H5 附近 5KM 领券 + 地图选点 + 卡包）**：`http://127.0.0.1:5178/consumer`（或 `/consumer.html`）
- **后台管理端（优惠券 / 门店 / 商品 / 领券记录）**：`http://127.0.0.1:5178/admin`（或 `/admin.html`）

---

## 三、主要接口列表

| 端 | 方法与路径 | 说明 |
| :--- | :--- | :--- |
| 消费者端 | `GET /api/consumer/coupons/nearby?lat=&lng=&radiusKm=5&userId=` | 查询附近 5KM 门店与去重后的可领优惠券 |
| 消费者端 | `POST /api/consumer/coupons/{couponId}/claim` | 领取优惠券（事务防超发 + 限领校验 + 5KM 二次校验） |
| 消费者端 | `GET /api/consumer/my-coupons?userId=` | 查询我的卡包 |
| 消费者端 | `POST /api/consumer/my-coupons/{id}/use?userId=` | 模拟核销已领取的优惠券 |
| 管理后台 | `GET / POST / PUT / PATCH / DELETE /api/admin/coupons` | 优惠券管理（含门店/商品范围绑定与上下架） |
| 管理后台 | `GET / POST / PUT / PATCH / DELETE /api/admin/stores` | 门店管理（含经纬度与营业状态切换） |
| 管理后台 | `GET / POST / PUT / PATCH / DELETE /api/admin/products` | 商品管理（含 SKU 与在售状态切换） |
| 管理后台 | `GET /api/admin/dashboard` / `/api/admin/claim-records` | 统计概览与领券核销记录 |

---

## 四、自动化测试

```bash
cd backend
mvn test
```

包含：
- `GeoUtilsTest`：Haversine 距离精度、4.98km vs 5.02km 严格 5KM 边界与 Bounding Box 覆盖验证（广州坐标）。
- `LbsCouponIntegrationTest`：验证新库启动为空（无自动填充）、广州附近门店筛选、多门店同券去重、停业门店过滤、超距领券拦截、限领与抢光拦截、后台增改停业对前台的实时响应。
