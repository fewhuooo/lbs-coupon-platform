# 近邻发券 · LBS 5KM 优惠券平台

基于 **Spring Boot 3.4.3 + MyBatis + Vue 3 (TypeScript / Tailwind CSS / Leaflet)** 实现的本地可运行 LBS 发券系统。系统提供**双运行模式**（默认 **SQLite 零配置本地模式** + **Docker MySQL 8.0 & Redis GEO 生产增强模式**），前端采用彻底解耦的多页应用（MPA）架构，包含**消费者端**与**后台管理端**两个独立页面。

---

## 一、核心工程亮点

1. **可插拔 LBS 空间索引（`StoreGeoLocator` 策略模式）**
   - **默认模式（`db`）**：SQLite / MySQL 两阶段查询——先通过经纬度 Bounding Box 外接矩形走 `(status, lat, lng)` 联合索引粗筛，再用 Haversine 球面距离公式精确过滤 `<= 5000m` 营业门店。
   - **增强模式（`redis`）**：启动及每 5 分钟定时通过读写锁（`ReentrantReadWriteLock`）与分布式预热锁（`lbs:stores:geo:warmup:lock`）协调，采用临时 Key + 原子 `RENAME` 零空窗预热 Redis GEO（`lbs:stores:geo`）；查询前校验就绪标记并在 Key 丢失时自动重建或降级 DB；门店增量同步使用分段锁 + 单店分布式协调锁，且仅在索引就绪时增量写入（未就绪时触发全量重建，杜绝残缺索引误标就绪与 `RENAME` 覆盖竞态）。
2. **多门店同券去重聚合**：一张券关联 5KM 内多家门店时，服务端按 `coupon_id` 去重，只展示 1 张券并高亮**最近可用门店与精确距离**，同时汇总附近所有可用门店与在售适用商品；若指定商品全部下架，该券自动隐藏并禁止领取。
3. **高并发秒杀限流、防超发与幂等防重**
   - **Redis Lua 库存预扣减闸门（`CouponStockGate`）**：`mysql-redis` 模式下先在 Redis 执行原子 Lua 脚本预扣减库存（`lbs:coupon:stock:{couponId}`），售罄请求直接在内存层拦截，未扣成功或前置失败自动执行 `INCR` 令牌补偿，后台改动券后通过 `AFTER_COMMIT` 驱逐缓存。
   - **分布式锁 + 有界自旋 + 事务外 I/O**：先在事务外执行幂等快检与 Redis GEO 候选店查询，再抢占 Redis `SET NX EX 10` 锁（支持 400ms 有界自旋重试，事务提交后 Lua 脚本原子释放），避免写事务持锁期间跨网络阻塞数据库连接池。
   - **行锁 + 版本号 + 库表约束兜底**：领券写事务首句通过 `SELECT ... FOR UPDATE` 锁定券行获取最新提交版本（MySQL InnoDB），校验库内实时门店坐标/状态后按 `WHERE id = ? AND version = ? AND remaining_stock > 0 ...` 原子扣减；核销将有效期条件直接下沉至 `UPDATE ... WHERE status = 'UNUSED' AND start_time <= ? AND end_time >= ?`；`user_coupons` 建立 `uk_user_coupon_seq` 与 `uk_user_coupon_idem` 唯一约束（禁止同用户跨券复用 `idempotencyKey`，冲突返回 `409`）。
4. **不可变发券快照 + 全实体乐观锁 + 引用与前端保护**
   - `user_coupons` 持久化领券瞬间的优惠券名称、类型、门槛、优惠额（`BigDecimal`）及有效期快照，后台修改券规则不会篡改用户已领卡包凭证；
   - 优惠券、门店、商品全量支持 `version` 乐观锁（`PUT` 强制校验版本，优惠券额外校验 `remainingStock <= totalStock - claimedCount`，`PATCH /status` 支持版本冲突拦截并返回 `409` 自动刷新回填，启动自动平滑迁移已有库表）；
   - 已被领取的优惠券禁止删除，仍被关联的门店或商品禁止删除（外键 `ON DELETE RESTRICT` + 全局异常映射 `DataIntegrityViolationException` / 锁冲突为 HTTP `409`）；
   - 前端请求内置 10 秒 `AbortController` 超时保护，超时/409/网络异常重试保留同一 `idempotencyKey` 防重复领券，消费端与管理端按实体独立锁定按钮并校请求/弹窗序号防串台乱序。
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
- `LbsCouponIntegrationTest`：空库无自动填充断言、广州各区 5KM 匹配与多门店去重、停业/下架商品自动隐藏、引用删除保护、不可变领券快照、优惠券/门店/商品全实体乐观锁 `409` 冲突与库存防超改（`totalStock - claimedCount`）、`idempotencyKey` 幂等重放及跨券防复用 `409`、以及 **20 线程并发抢 5 张券 + 同用户 10 线程并发抢限领券 + 10 线程并发核销同一张券**压测（零超发、零超领、零重复核销）。
