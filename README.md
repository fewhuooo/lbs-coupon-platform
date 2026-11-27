# 近邻发券 · LBS 5KM 优惠券平台

基于 **Spring Boot 3.4.3 + MyBatis + Vue 3 (TypeScript / Tailwind CSS / Leaflet)** 实现的本地可运行 LBS 发券系统。系统提供**双运行模式**（默认 **SQLite 零配置本地模式** + **Docker MySQL 8.0 & Redis GEO 生产增强模式**），前端采用彻底解耦的多页应用（MPA）架构，包含**消费者端**与**后台管理端**两个独立页面。

---

## 一、核心工程亮点

1. **可插拔 LBS 空间索引（`StoreGeoLocator` 策略模式）**
   - **默认模式（`db`）**：SQLite / MySQL 两阶段查询——先通过经纬度 Bounding Box 外接矩形走 `(status, lat, lng)` 联合索引粗筛，再用 Haversine 球面距离公式精确过滤 `<= 5000m` 营业门店。
   - **增强模式（`redis`）**：启动预热全量营业门店到 Redis GEO（`lbs:stores:geo`），使用 `GEORADIUS / GEOSEARCH` 毫秒级按距离升序检索；门店新增、改址、停业或删除时通过 `@TransactionalEventListener(AFTER_COMMIT)` 同步 Redis 索引；Redis 异常时自动降级回 DB 查询。
2. **多门店同券去重聚合**：一张券关联 5KM 内多家门店时，服务端按 `coupon_id` 去重，只展示 1 张券并高亮**最近可用门店与精确距离**，同时汇总附近所有可用门店与在售适用商品；若指定商品全部下架，该券自动隐藏并禁止领取。
3. **高并发防超发、防超领与幂等防重**
   - **分布式防重锁**：`mysql-redis` 模式下领券先抢占 Redis `SET NX EX 5` 分布式锁（事务外加锁、事务提交后 Lua 脚本原子释放），拦截高频连点。
   - **数据库最终一致性**：`UPDATE coupons SET remaining_stock = remaining_stock - 1, version = version + 1 WHERE id = ? AND remaining_stock > 0 AND status = 'ACTIVE' ...` 原子扣减库存；`user_coupons` 建立 `UNIQUE(user_id, coupon_id, claim_seq)` 与 `UNIQUE(user_id, idempotency_key)` 唯一约束，配合 `CHECK` 约束从库表层兜底防超发、防超领并支持 `idempotencyKey` 幂等重放。
4. **不可变发券快照 + 乐观锁 + 引用删除保护**
   - `user_coupons` 持久化领券瞬间的优惠券名称、类型、门槛、优惠额（`BigDecimal`）及有效期快照，后台修改券规则不会篡改用户已领卡包凭证；
   - 后台更新优惠券携带 `version` 乐观锁（冲突返回 `409`）且校验总库存不得小于已领数量；
   - 已被领取的优惠券禁止删除（仅允许下架），仍被优惠券关联的门店或商品禁止删除（外键 `ON DELETE RESTRICT` + 业务前置校验）。
5. **全链路可观测性**：`TraceLoggingFilter` 为每个 `/api/**` 请求注入 `MDC(traceId)` 与响应头 `X-Trace-Id`，记录接口耗时。

---

## 二、环境要求与本地启动

### 方式 A：默认零配置模式（SQLite，无需安装 MySQL / Redis）

```bash
# 1. 启动后端（默认端口 8088）
cd backend
mvn spring-boot:run

# 2. （可选）写入广州各商圈演示数据（SQLite 启动仅建表不做自动填充）
node scripts/seed-guangzhou.mjs

# 3. 启动前端（默认端口 5178）
cd frontend
pnpm install
pnpm dev
```

### 方式 B：生产增强模式（Docker MySQL 8.0 + Redis 7 GEO）

```bash
# 1. 拉起 MySQL (13306) 与 Redis (16379)
docker compose up -d

# 2. 使用 mysql-redis Profile 启动后端（自动建表并预热 Redis GEO）
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=mysql-redis

# 3. （可选）写入广州演示数据（会自动同步写入 MySQL 与 Redis GEO）
node scripts/seed-guangzhou.mjs

# 4. 启动前端
cd frontend
pnpm install
pnpm dev
```

两个**完全解耦的独立页面**访问地址：
- **消费者端**：`http://127.0.0.1:5178/consumer`（或 `/consumer.html`）
- **后台管理端**：`http://127.0.0.1:5178/admin`（或 `/admin.html`）

---

## 三、自动化测试（含多线程并发压测）

```bash
cd backend
mvn test
```

覆盖测试项：
- `GeoUtilsTest`：Haversine 距离精度、4.98km vs 5.02km 严格 5KM 边界、Bounding Box 覆盖；
- `LbsCouponIntegrationTest`：空库无自动填充断言、广州各区 5KM 匹配与多门店去重、停业/下架商品自动隐藏、引用删除保护、不可变领券快照、乐观锁 `409` 冲突、`idempotencyKey` 幂等重放、以及 **20 线程并发抢 5 张券 + 同用户 10 线程并发抢限领券**压测（零超发、零超领）。
