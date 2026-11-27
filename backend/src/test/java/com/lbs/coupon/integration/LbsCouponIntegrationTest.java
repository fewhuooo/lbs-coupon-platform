package com.lbs.coupon.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class LbsCouponIntegrationTest {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private final List<Long> storeIds = new ArrayList<>();
    private final List<Long> productIds = new ArrayList<>();
    private final List<Long> couponIds = new ArrayList<>();

    @DynamicPropertySource
    static void configureTestDb(DynamicPropertyRegistry registry) throws Exception {
        Path testDir = Path.of("target", "test-db");
        Files.createDirectories(testDir);
        String dbFile = testDir.resolve("lbs-test-" + UUID.randomUUID() + ".db").toAbsolutePath().toString();
        registry.add("app.db.path", () -> dbFile);
    }

    @Test
    @Order(1)
    void testFreshDatabaseHasNoAutoSeededDataAndSeedGuangzhouFixtures() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalStores").value(0))
                .andExpect(jsonPath("$.data.totalProducts").value(0))
                .andExpect(jsonPath("$.data.totalCoupons").value(0))
                .andExpect(jsonPath("$.data.totalClaimed").value(0));

        // Seed 9 Guangzhou stores via Admin API
        List<Map<String, Object>> storePayloads = List.of(
                Map.of("name", "正佳广场旗舰店", "address", "天河区天河路228号正佳广场1F", "city", "广州市", "lat", 23.1323, "lng", 113.3279, "status", "ACTIVE"),
                Map.of("name", "珠江新城 K11 店", "address", "天河区珠江东路6号K11购物艺术中心B1", "city", "广州市", "lat", 23.1185, "lng", 113.3266, "status", "ACTIVE"),
                Map.of("name", "东山口洋房店", "address", "越秀区恤孤院路9号东山口历史街区", "city", "广州市", "lat", 23.1242, "lng", 113.2948, "status", "ACTIVE"),
                Map.of("name", "广州塔广场店", "address", "海珠区阅江西路222号广州塔广场1F", "city", "广州市", "lat", 23.1088, "lng", 113.3244, "status", "ACTIVE"),
                Map.of("name", "琶洲保利广场店", "address", "海珠区新港东路10号保利广场1F", "city", "广州市", "lat", 23.0995, "lng", 113.3645, "status", "ACTIVE"),
                Map.of("name", "北京路天河城店", "address", "越秀区北京路168号粤海仰忠汇1F", "city", "广州市", "lat", 23.1240, "lng", 113.2682, "status", "ACTIVE"),
                Map.of("name", "永庆坊骑楼店", "address", "荔湾区恩宁路99号永庆坊二期", "city", "广州市", "lat", 23.1142, "lng", 113.2398, "status", "ACTIVE"),
                Map.of("name", "番禺大学城 GOGO 新天地店", "address", "番禺区大学城中二横路1号GOGO新天地1F", "city", "广州市", "lat", 23.0475, "lng", 113.3895, "status", "ACTIVE"),
                Map.of("name", "太古汇装修停业测试店", "address", "天河区天河路383号太古汇M层（装修暂休）", "city", "广州市", "lat", 23.1332, "lng", 113.3328, "status", "INACTIVE")
        );
        for (Map<String, Object> body : storePayloads) {
            MvcResult res = mockMvc.perform(post("/api/admin/stores")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isOk())
                    .andReturn();
            storeIds.add(objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("id").asLong());
        }

        // Seed 6 Guangzhou products via Admin API
        List<Map<String, Object>> productPayloads = List.of(
                Map.of("name", "手打鸭屎香柠檬茶", "sku", "SKU-GZ01", "category", "广式茶饮", "price", 22.0, "status", "ACTIVE"),
                Map.of("name", "冰博克鸳鸯拿铁", "sku", "SKU-GZ02", "category", "精品咖啡", "price", 28.0, "status", "ACTIVE"),
                Map.of("name", "陈皮红豆沙牛乳", "sku", "SKU-GZ03", "category", "广式茶饮", "price", 26.0, "status", "ACTIVE"),
                Map.of("name", "冷萃青柠美式", "sku", "SKU-GZ04", "category", "精品咖啡", "price", 24.0, "status", "ACTIVE"),
                Map.of("name", "现烤冰火菠萝油", "sku", "SKU-BK01", "category", "广式烘焙", "price", 16.0, "status", "ACTIVE"),
                Map.of("name", "顺德双皮奶布丁", "sku", "SKU-BK03", "category", "糖水甜品", "price", 25.0, "status", "ACTIVE")
        );
        for (Map<String, Object> body : productPayloads) {
            MvcResult res = mockMvc.perform(post("/api/admin/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isOk())
                    .andReturn();
            productIds.add(objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("id").asLong());
        }

        String start = LocalDateTime.now().minusDays(30).format(FMT);
        String end = LocalDateTime.now().plusDays(90).format(FMT);

        // Seed 6 representative coupons (indices 0..5)
        List<Map<String, Object>> couponPayloads = List.of(
                Map.ofEntries(
                        Map.entry("title", "羊城通用 · 满50减15"),
                        Map.entry("description", "广州全部营业门店与全品类商品通用"),
                        Map.entry("couponType", "FULL_REDUCTION"),
                        Map.entry("thresholdAmount", 50.0),
                        Map.entry("discountValue", 15.0),
                        Map.entry("totalStock", 100),
                        Map.entry("perUserLimit", 2),
                        Map.entry("startTime", start),
                        Map.entry("endTime", end),
                        Map.entry("status", "ACTIVE"),
                        Map.entry("storeScope", "ALL"),
                        Map.entry("productScope", "ALL"),
                        Map.entry("storeIds", List.of()),
                        Map.entry("productIds", List.of())
                ),
                Map.ofEntries(
                        Map.entry("title", "天河珠江新城专享 · 饮品立减8元"),
                        Map.entry("description", "天河、珠江新城、广州塔及东山口四店饮品可用"),
                        Map.entry("couponType", "CASH"),
                        Map.entry("thresholdAmount", 0.0),
                        Map.entry("discountValue", 8.0),
                        Map.entry("totalStock", 50),
                        Map.entry("perUserLimit", 1),
                        Map.entry("startTime", start),
                        Map.entry("endTime", end),
                        Map.entry("status", "ACTIVE"),
                        Map.entry("storeScope", "SELECTED"),
                        Map.entry("productScope", "SELECTED"),
                        Map.entry("storeIds", List.of(storeIds.get(0), storeIds.get(1), storeIds.get(2), storeIds.get(3))),
                        Map.entry("productIds", List.of(productIds.get(0), productIds.get(1), productIds.get(2), productIds.get(3)))
                ),
                Map.ofEntries(
                        Map.entry("title", "老城骑楼漫游 · 烘焙糖水8.5折"),
                        Map.entry("description", "东山口、北京路、永庆坊指定烘焙糖水适用"),
                        Map.entry("couponType", "DISCOUNT"),
                        Map.entry("thresholdAmount", 30.0),
                        Map.entry("discountValue", 8.5),
                        Map.entry("totalStock", 30),
                        Map.entry("perUserLimit", 1),
                        Map.entry("startTime", start),
                        Map.entry("endTime", end),
                        Map.entry("status", "ACTIVE"),
                        Map.entry("storeScope", "SELECTED"),
                        Map.entry("productScope", "SELECTED"),
                        Map.entry("storeIds", List.of(storeIds.get(2), storeIds.get(5), storeIds.get(6))),
                        Map.entry("productIds", List.of(productIds.get(4), productIds.get(5)))
                ),
                Map.ofEntries(
                        Map.entry("title", "越秀荔湾限定 · 满80减25"),
                        Map.entry("description", "北京路与永庆坊门店专享"),
                        Map.entry("couponType", "FULL_REDUCTION"),
                        Map.entry("thresholdAmount", 80.0),
                        Map.entry("discountValue", 25.0),
                        Map.entry("totalStock", 40),
                        Map.entry("perUserLimit", 1),
                        Map.entry("startTime", start),
                        Map.entry("endTime", end),
                        Map.entry("status", "ACTIVE"),
                        Map.entry("storeScope", "SELECTED"),
                        Map.entry("productScope", "ALL"),
                        Map.entry("storeIds", List.of(storeIds.get(5), storeIds.get(6))),
                        Map.entry("productIds", List.of())
                ),
                Map.ofEntries(
                        Map.entry("title", "琶洲展商特惠 · 满40减12"),
                        Map.entry("description", "琶洲保利广场店专享"),
                        Map.entry("couponType", "FULL_REDUCTION"),
                        Map.entry("thresholdAmount", 40.0),
                        Map.entry("discountValue", 12.0),
                        Map.entry("totalStock", 30),
                        Map.entry("perUserLimit", 1),
                        Map.entry("startTime", start),
                        Map.entry("endTime", end),
                        Map.entry("status", "ACTIVE"),
                        Map.entry("storeScope", "SELECTED"),
                        Map.entry("productScope", "ALL"),
                        Map.entry("storeIds", List.of(storeIds.get(4))),
                        Map.entry("productIds", List.of())
                ),
                Map.ofEntries(
                        Map.entry("title", "正佳限时秒杀 · 立减10元（已抢光）"),
                        Map.entry("description", "售罄状态展示示例"),
                        Map.entry("couponType", "CASH"),
                        Map.entry("thresholdAmount", 0.0),
                        Map.entry("discountValue", 10.0),
                        Map.entry("totalStock", 20),
                        Map.entry("remainingStock", 0),
                        Map.entry("perUserLimit", 1),
                        Map.entry("startTime", start),
                        Map.entry("endTime", end),
                        Map.entry("status", "ACTIVE"),
                        Map.entry("storeScope", "SELECTED"),
                        Map.entry("productScope", "ALL"),
                        Map.entry("storeIds", List.of(storeIds.get(0), storeIds.get(1))),
                        Map.entry("productIds", List.of())
                )
        );
        for (Map<String, Object> body : couponPayloads) {
            MvcResult res = mockMvc.perform(post("/api/admin/coupons")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isOk())
                    .andReturn();
            couponIds.add(objectMapper.readTree(res.getResponse().getContentAsString()).get("data").get("id").asLong());
        }
    }

    @Test
    @Order(2)
    void testTianheNearbyQueryDeduplicationAndInactiveStoreExclusion() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/consumer/coupons/nearby")
                        .param("lat", "23.1320")
                        .param("lng", "113.3245")
                        .param("radiusKm", "5")
                        .param("userId", "user_gz_th"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
        JsonNode nearbyStores = data.get("nearbyStores");
        assertEquals(4, nearbyStores.size(), "Tianhe Sports Center should match 4 active stores within 5KM");

        List<String> storeNames = nearbyStores.findValuesAsText("name");
        assertTrue(storeNames.contains("正佳广场旗舰店"));
        assertTrue(storeNames.contains("珠江新城 K11 店"));
        assertTrue(storeNames.contains("广州塔广场店"));
        assertTrue(storeNames.contains("东山口洋房店"));
        assertFalse(storeNames.contains("太古汇装修停业测试店"), "Inactive store must not be matched");
        assertFalse(storeNames.contains("琶洲保利广场店"), "Pazhou at ~5.46km must be excluded");

        JsonNode coupons = data.get("coupons");
        List<String> couponTitles = coupons.findValuesAsText("title");
        assertTrue(couponTitles.contains("羊城通用 · 满50减15"));
        assertTrue(couponTitles.contains("天河珠江新城专享 · 饮品立减8元"));
        assertTrue(couponTitles.contains("老城骑楼漫游 · 烘焙糖水8.5折"));
        assertTrue(couponTitles.contains("正佳限时秒杀 · 立减10元（已抢光）"));
        assertFalse(couponTitles.contains("越秀荔湾限定 · 满80减25"));
        assertFalse(couponTitles.contains("琶洲展商特惠 · 满40减12"));

        long tianheCount = couponTitles.stream().filter("天河珠江新城专享 · 饮品立减8元"::equals).count();
        assertEquals(1, tianheCount, "Multi-store coupon must be deduplicated into a single card");
        assertTrue(coupons.get(0).get("claimable").asBoolean(), "Claimable coupons must sort before sold-out coupons");
        assertEquals("SOLD_OUT", coupons.get(coupons.size() - 1).get("unclaimableReason").asText());

        for (JsonNode c : coupons) {
            if ("天河珠江新城专享 · 饮品立减8元".equals(c.get("title").asText())) {
                assertEquals("正佳广场旗舰店", c.get("nearestStore").get("name").asText());
                assertEquals(4, c.get("matchedStoreCount").asInt());
                assertEquals(4, c.get("applicableProducts").size());
                assertTrue(c.get("claimable").asBoolean());
            }
            if ("正佳限时秒杀 · 立减10元（已抢光）".equals(c.get("title").asText())) {
                assertFalse(c.get("claimable").asBoolean());
                assertEquals("SOLD_OUT", c.get("unclaimableReason").asText());
            }
        }
    }

    @Test
    @Order(3)
    void testBeijingRoadNearbyShift() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/consumer/coupons/nearby")
                        .param("lat", "23.1246")
                        .param("lng", "113.2690")
                        .param("radiusKm", "5")
                        .param("userId", "user_gz_bj"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode coupons = objectMapper.readTree(result.getResponse().getContentAsString()).get("data").get("coupons");
        boolean foundYuexiuCoupon = false;
        for (JsonNode c : coupons) {
            if ("越秀荔湾限定 · 满80减25".equals(c.get("title").asText())) {
                foundYuexiuCoupon = true;
                assertEquals("北京路天河城店", c.get("nearestStore").get("name").asText());
                assertEquals(2, c.get("matchedStoreCount").asInt());
            }
        }
        assertTrue(foundYuexiuCoupon, "Beijing Road must match 越秀荔湾限定 coupon");
    }

    @Test
    @Order(4)
    void testHuaduSuburbReturnsZeroStoresAndCoupons() throws Exception {
        mockMvc.perform(get("/api/consumer/coupons/nearby")
                        .param("lat", "23.3860")
                        .param("lng", "113.2200")
                        .param("radiusKm", "5")
                        .param("userId", "user_gz_hd"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nearbyStores.length()").value(0))
                .andExpect(jsonPath("$.data.coupons.length()").value(0));
    }

    @Test
    @Order(5)
    void testClaimLimitStockAndRedeemFlow() throws Exception {
        Long tianheCouponId = couponIds.get(1);
        String claimBody = objectMapper.writeValueAsString(Map.of(
                "userId", "test_gz_user",
                "lat", 23.1320,
                "lng", 113.3245,
                "radiusKm", 5.0
        ));

        MvcResult claimRes = mockMvc.perform(post("/api/consumer/coupons/" + tianheCouponId + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.matchedStoreName").value("正佳广场旗舰店"))
                .andExpect(jsonPath("$.data.status").value("UNUSED"))
                .andReturn();

        long userCouponId = objectMapper.readTree(claimRes.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        // Second claim exceeds perUserLimit = 1
        mockMvc.perform(post("/api/consumer/coupons/" + tianheCouponId + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(get("/api/consumer/my-coupons").param("userId", "test_gz_user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(post("/api/consumer/my-coupons/" + userCouponId + "/use")
                        .param("userId", "test_gz_user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("USED"));
    }

    @Test
    @Order(6)
    void testOutOfRangeAndSoldOutClaimsRejected() throws Exception {
        String tianheBody = objectMapper.writeValueAsString(Map.of(
                "userId", "test_gz_guard",
                "lat", 23.1320,
                "lng", 113.3245,
                "radiusKm", 5.0
        ));

        // Pazhou coupon (~5.46km away) must be rejected
        mockMvc.perform(post("/api/consumer/coupons/" + couponIds.get(4) + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tianheBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // Sold-out Zhengjia coupon must be rejected
        mockMvc.perform(post("/api/consumer/coupons/" + couponIds.get(5) + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tianheBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // Invalid coordinate type must return 400 cleanly
        mockMvc.perform(get("/api/consumer/coupons/nearby")
                        .param("lat", "abc")
                        .param("lng", "113.3245"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @Order(7)
    void testAdminCreationToConsumerReactivityAndStoreDisable() throws Exception {
        // 1. Admin creates a store in Zengcheng (23.2610, 113.8108)
        String storeReq = objectMapper.writeValueAsString(Map.of(
                "name", "增城万达体验店",
                "address", "增城区增城大道69号万达广场1F",
                "city", "广州市",
                "lat", 23.2610,
                "lng", 113.8108,
                "status", "ACTIVE"
        ));
        MvcResult storeRes = mockMvc.perform(post("/api/admin/stores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(storeReq))
                .andExpect(status().isOk())
                .andReturn();
        long newStoreId = objectMapper.readTree(storeRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        // 2. Admin creates a product
        String productReq = objectMapper.writeValueAsString(Map.of(
                "name", "增城挂绿荔枝气泡茶",
                "sku", "SKU-ZC01",
                "category", "广式茶饮",
                "price", 26.0,
                "status", "ACTIVE"
        ));
        MvcResult productRes = mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productReq))
                .andExpect(status().isOk())
                .andReturn();
        long newProductId = objectMapper.readTree(productRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        // 3. Admin creates a coupon bound to that store and product
        String couponReq = objectMapper.writeValueAsString(Map.ofEntries(
                Map.entry("title", "增城开业立减6元"),
                Map.entry("description", "增城万达体验店专属"),
                Map.entry("couponType", "CASH"),
                Map.entry("thresholdAmount", 0.0),
                Map.entry("discountValue", 6.0),
                Map.entry("totalStock", 10),
                Map.entry("perUserLimit", 1),
                Map.entry("startTime", LocalDateTime.now().minusDays(1).format(FMT)),
                Map.entry("endTime", LocalDateTime.now().plusDays(10).format(FMT)),
                Map.entry("status", "ACTIVE"),
                Map.entry("storeScope", "SELECTED"),
                Map.entry("productScope", "SELECTED"),
                Map.entry("storeIds", List.of(newStoreId)),
                Map.entry("productIds", List.of(newProductId))
        ));
        MvcResult couponRes = mockMvc.perform(post("/api/admin/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(couponReq))
                .andExpect(status().isOk())
                .andReturn();
        long newCouponId = objectMapper.readTree(couponRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        // 4. Consumer at Zengcheng sees both selected-store coupon and ALL-store coupon
        MvcResult nearbyRes = mockMvc.perform(get("/api/consumer/coupons/nearby")
                        .param("lat", "23.2600")
                        .param("lng", "113.8100")
                        .param("radiusKm", "5")
                        .param("userId", "user_zc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nearbyStores.length()").value(1))
                .andExpect(jsonPath("$.data.coupons.length()").value(2))
                .andReturn();

        JsonNode coupons = objectMapper.readTree(nearbyRes.getResponse().getContentAsString()).get("data").get("coupons");
        List<String> titles = coupons.findValuesAsText("title");
        assertTrue(titles.contains("增城开业立减6元"));
        assertTrue(titles.contains("羊城通用 · 满50减15"));

        String zcClaimBody = objectMapper.writeValueAsString(Map.of(
                "userId", "user_zc",
                "lat", 23.2600,
                "lng", 113.8100,
                "radiusKm", 5.0
        ));
        mockMvc.perform(post("/api/consumer/coupons/" + newCouponId + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(zcClaimBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matchedStoreName").value("增城万达体验店"));

        // 5. Admin disables the store -> Consumer at Zengcheng sees 0 stores and 0 coupons
        mockMvc.perform(patch("/api/admin/stores/" + newStoreId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/consumer/coupons/nearby")
                        .param("lat", "23.2600")
                        .param("lng", "113.8100")
                        .param("radiusKm", "5")
                        .param("userId", "user_zc"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Trace-Id"))
                .andExpect(jsonPath("$.data.nearbyStores.length()").value(0))
                .andExpect(jsonPath("$.data.coupons.length()").value(0));
    }

    @Test
    @Order(8)
    void testDeletionProtectionForBoundEntitiesAndClaimedCoupons() throws Exception {
        // Bound store cannot be deleted
        mockMvc.perform(delete("/api/admin/stores/" + storeIds.get(0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // Bound product cannot be deleted
        mockMvc.perform(delete("/api/admin/products/" + productIds.get(0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // Claimed coupon cannot be deleted
        mockMvc.perform(delete("/api/admin/coupons/" + couponIds.get(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @Order(9)
    void testImmutableClaimSnapshotAndOptimisticLockConflict() throws Exception {
        Long couponId = couponIds.get(0); // 羊城通用 · 满50减15
        String claimBody = objectMapper.writeValueAsString(Map.of(
                "userId", "user_snapshot",
                "lat", 23.1320,
                "lng", 113.3245,
                "radiusKm", 5.0
        ));
        mockMvc.perform(post("/api/consumer/coupons/" + couponId + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.discountValue").value(15));

        MvcResult detailRes = mockMvc.perform(get("/api/admin/coupons/" + couponId))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cNode = objectMapper.readTree(detailRes.getResponse().getContentAsString()).get("data");
        int currentVersion = cNode.get("version").asInt();

        String updatePayload = objectMapper.writeValueAsString(Map.ofEntries(
                Map.entry("title", cNode.get("title").asText()),
                Map.entry("description", cNode.get("description").asText()),
                Map.entry("couponType", "FULL_REDUCTION"),
                Map.entry("thresholdAmount", 50.0),
                Map.entry("discountValue", 20.0),
                Map.entry("totalStock", cNode.get("totalStock").asInt()),
                Map.entry("remainingStock", cNode.get("remainingStock").asInt()),
                Map.entry("perUserLimit", cNode.get("perUserLimit").asInt()),
                Map.entry("startTime", cNode.get("startTime").asText()),
                Map.entry("endTime", cNode.get("endTime").asText()),
                Map.entry("status", "ACTIVE"),
                Map.entry("storeScope", "ALL"),
                Map.entry("productScope", "ALL"),
                Map.entry("storeIds", List.of()),
                Map.entry("productIds", List.of()),
                Map.entry("version", currentVersion)
        ));

        // First update with valid version succeeds
        mockMvc.perform(put("/api/admin/coupons/" + couponId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.discountValue").value(20));

        // Second update with stale version returns 409 Conflict
        mockMvc.perform(put("/api/admin/coupons/" + couponId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        // Claimed wallet record retains original 15.0 snapshot
        mockMvc.perform(get("/api/consumer/my-coupons").param("userId", "user_snapshot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].discountValue").value(15));
    }

    @Test
    @Order(10)
    void testIdempotencyKeyReplay() throws Exception {
        Long couponId = couponIds.get(0);
        MvcResult beforeRes = mockMvc.perform(get("/api/admin/coupons/" + couponId))
                .andExpect(status().isOk())
                .andReturn();
        int stockBefore = objectMapper.readTree(beforeRes.getResponse().getContentAsString())
                .get("data").get("remainingStock").asInt();

        String idemBody = objectMapper.writeValueAsString(Map.of(
                "userId", "user_idem",
                "lat", 23.1320,
                "lng", 113.3245,
                "radiusKm", 5.0,
                "idempotencyKey", "idem-key-1001"
        ));

        MvcResult first = mockMvc.perform(post("/api/consumer/coupons/" + couponId + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(idemBody))
                .andExpect(status().isOk())
                .andReturn();
        long firstId = objectMapper.readTree(first.getResponse().getContentAsString()).get("data").get("id").asLong();

        MvcResult second = mockMvc.perform(post("/api/consumer/coupons/" + couponId + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(idemBody))
                .andExpect(status().isOk())
                .andReturn();
        long secondId = objectMapper.readTree(second.getResponse().getContentAsString()).get("data").get("id").asLong();

        assertEquals(firstId, secondId, "Replaying idempotencyKey must return identical userCouponId");

        mockMvc.perform(get("/api/admin/coupons/" + couponId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingStock").value(stockBefore - 1));
    }

    @Test
    @Order(11)
    void testAllBoundProductsInactiveHidesCouponAndBlocksClaim() throws Exception {
        String prodReq = objectMapper.writeValueAsString(Map.of(
                "name", "下架隐藏测试特饮",
                "sku", "SKU-HIDE-01",
                "category", "广式茶饮",
                "price", 20.0,
                "status", "ACTIVE"
        ));
        MvcResult prodRes = mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prodReq))
                .andExpect(status().isOk())
                .andReturn();
        long prodId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        String couponReq = objectMapper.writeValueAsString(Map.ofEntries(
                Map.entry("title", "特定特饮立减5元"),
                Map.entry("description", "用于验证商品全部下架后券隐藏"),
                Map.entry("couponType", "CASH"),
                Map.entry("thresholdAmount", 0.0),
                Map.entry("discountValue", 5.0),
                Map.entry("totalStock", 10),
                Map.entry("perUserLimit", 1),
                Map.entry("startTime", LocalDateTime.now().minusDays(1).format(FMT)),
                Map.entry("endTime", LocalDateTime.now().plusDays(10).format(FMT)),
                Map.entry("status", "ACTIVE"),
                Map.entry("storeScope", "ALL"),
                Map.entry("productScope", "SELECTED"),
                Map.entry("storeIds", List.of()),
                Map.entry("productIds", List.of(prodId))
        ));
        MvcResult couponRes = mockMvc.perform(post("/api/admin/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(couponReq))
                .andExpect(status().isOk())
                .andReturn();
        long cid = objectMapper.readTree(couponRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        // Disable the only bound product
        mockMvc.perform(patch("/api/admin/products/" + prodId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk());

        MvcResult nearbyRes = mockMvc.perform(get("/api/consumer/coupons/nearby")
                        .param("lat", "23.1320")
                        .param("lng", "113.3245")
                        .param("radiusKm", "5")
                        .param("userId", "user_hide_check"))
                .andExpect(status().isOk())
                .andReturn();
        List<String> titles = objectMapper.readTree(nearbyRes.getResponse().getContentAsString())
                .get("data").get("coupons").findValuesAsText("title");
        assertFalse(titles.contains("特定特饮立减5元"), "Coupon with all bound products inactive must be hidden");

        String claimBody = objectMapper.writeValueAsString(Map.of(
                "userId", "user_hide_check",
                "lat", 23.1320,
                "lng", 113.3245,
                "radiusKm", 5.0
        ));
        mockMvc.perform(post("/api/consumer/coupons/" + cid + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // Clean up unused coupon so later tests don't see extra items
        mockMvc.perform(delete("/api/admin/coupons/" + cid))
                .andExpect(status().isOk());
    }

    @Test
    @Order(12)
    void testMultiThreadedConcurrentStockContention() throws Exception {
        String couponReq = objectMapper.writeValueAsString(Map.ofEntries(
                Map.entry("title", "高并发抢购券 · 立减5元"),
                Map.entry("description", "20线程抢5张库存"),
                Map.entry("couponType", "CASH"),
                Map.entry("thresholdAmount", 0.0),
                Map.entry("discountValue", 5.0),
                Map.entry("totalStock", 5),
                Map.entry("perUserLimit", 1),
                Map.entry("startTime", LocalDateTime.now().minusDays(1).format(FMT)),
                Map.entry("endTime", LocalDateTime.now().plusDays(10).format(FMT)),
                Map.entry("status", "ACTIVE"),
                Map.entry("storeScope", "ALL"),
                Map.entry("productScope", "ALL"),
                Map.entry("storeIds", List.of()),
                Map.entry("productIds", List.of())
        ));
        MvcResult createRes = mockMvc.perform(post("/api/admin/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(couponReq))
                .andExpect(status().isOk())
                .andReturn();
        long cid = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final String uid = "conc_user_" + i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    String body = objectMapper.writeValueAsString(Map.of(
                            "userId", uid,
                            "lat", 23.1320,
                            "lng", 113.3245,
                            "radiusKm", 5.0
                    ));
                    int httpStatus = mockMvc.perform(post("/api/consumer/coupons/" + cid + "/claim")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                    if (httpStatus == 200) {
                        successCount.incrementAndGet();
                    } else {
                        failCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                }
            }));
        }

        ready.await();
        start.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertEquals(5, successCount.get(), "Exactly 5 claims should succeed for 5 stock");
        assertEquals(15, failCount.get(), "Remaining 15 concurrent claims must fail");

        mockMvc.perform(get("/api/admin/coupons/" + cid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingStock").value(0))
                .andExpect(jsonPath("$.data.claimedCount").value(5));
    }

    @Test
    @Order(13)
    void testMultiThreadedSameUserPerUserLimitContention() throws Exception {
        String couponReq = objectMapper.writeValueAsString(Map.ofEntries(
                Map.entry("title", "同用户并发限领测试券"),
                Map.entry("description", "10线程同用户抢限领1张"),
                Map.entry("couponType", "CASH"),
                Map.entry("thresholdAmount", 0.0),
                Map.entry("discountValue", 3.0),
                Map.entry("totalStock", 20),
                Map.entry("perUserLimit", 1),
                Map.entry("startTime", LocalDateTime.now().minusDays(1).format(FMT)),
                Map.entry("endTime", LocalDateTime.now().plusDays(10).format(FMT)),
                Map.entry("status", "ACTIVE"),
                Map.entry("storeScope", "ALL"),
                Map.entry("productScope", "ALL"),
                Map.entry("storeIds", List.of()),
                Map.entry("productIds", List.of())
        ));
        MvcResult createRes = mockMvc.perform(post("/api/admin/coupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(couponReq))
                .andExpect(status().isOk())
                .andReturn();
        long cid = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    String body = objectMapper.writeValueAsString(Map.of(
                            "userId", "conc_same_user",
                            "lat", 23.1320,
                            "lng", 113.3245,
                            "radiusKm", 5.0
                    ));
                    int httpStatus = mockMvc.perform(post("/api/consumer/coupons/" + cid + "/claim")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                    if (httpStatus == 200) {
                        successCount.incrementAndGet();
                    } else {
                        failCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                }
            }));
        }

        ready.await();
        start.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertEquals(1, successCount.get(), "Exactly 1 claim should succeed when perUserLimit=1");
        assertEquals(9, failCount.get(), "Remaining 9 concurrent claims by same user must fail");

        mockMvc.perform(get("/api/admin/coupons/" + cid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingStock").value(19))
                .andExpect(jsonPath("$.data.claimedCount").value(1));
    }

    @Test
    @Order(14)
    void testAdminStockOversellAndMissingVersionRejected() throws Exception {
        Long couponId = couponIds.get(0);
        MvcResult detailRes = mockMvc.perform(get("/api/admin/coupons/" + couponId))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cNode = objectMapper.readTree(detailRes.getResponse().getContentAsString()).get("data");
        int currentVersion = cNode.get("version").asInt();
        int totalStock = cNode.get("totalStock").asInt();

        // Missing version must be rejected with 400
        String missingVersionBody = objectMapper.writeValueAsString(Map.ofEntries(
                Map.entry("title", cNode.get("title").asText()),
                Map.entry("description", cNode.get("description").asText()),
                Map.entry("couponType", cNode.get("couponType").asText()),
                Map.entry("thresholdAmount", cNode.get("thresholdAmount").asDouble()),
                Map.entry("discountValue", cNode.get("discountValue").asDouble()),
                Map.entry("totalStock", totalStock),
                Map.entry("remainingStock", cNode.get("remainingStock").asInt()),
                Map.entry("perUserLimit", cNode.get("perUserLimit").asInt()),
                Map.entry("startTime", cNode.get("startTime").asText()),
                Map.entry("endTime", cNode.get("endTime").asText()),
                Map.entry("status", cNode.get("status").asText()),
                Map.entry("storeScope", cNode.get("storeScope").asText()),
                Map.entry("productScope", cNode.get("productScope").asText()),
                Map.entry("storeIds", List.of()),
                Map.entry("productIds", List.of())
        ));
        mockMvc.perform(put("/api/admin/coupons/" + couponId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingVersionBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // Setting remainingStock > totalStock - claimedCount must be rejected with 400
        String oversellBody = objectMapper.writeValueAsString(Map.ofEntries(
                Map.entry("title", cNode.get("title").asText()),
                Map.entry("description", cNode.get("description").asText()),
                Map.entry("couponType", cNode.get("couponType").asText()),
                Map.entry("thresholdAmount", cNode.get("thresholdAmount").asDouble()),
                Map.entry("discountValue", cNode.get("discountValue").asDouble()),
                Map.entry("totalStock", totalStock),
                Map.entry("remainingStock", totalStock),
                Map.entry("perUserLimit", cNode.get("perUserLimit").asInt()),
                Map.entry("startTime", cNode.get("startTime").asText()),
                Map.entry("endTime", cNode.get("endTime").asText()),
                Map.entry("status", cNode.get("status").asText()),
                Map.entry("storeScope", cNode.get("storeScope").asText()),
                Map.entry("productScope", cNode.get("productScope").asText()),
                Map.entry("storeIds", List.of()),
                Map.entry("productIds", List.of()),
                Map.entry("version", currentVersion)
        ));
        mockMvc.perform(put("/api/admin/coupons/" + couponId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oversellBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // PATCH /status with stale version must return 409 Conflict
        mockMvc.perform(patch("/api/admin/coupons/" + couponId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\",\"version\":" + (currentVersion + 99) + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    @Order(15)
    void testCrossCouponIdempotencyKeyRejected() throws Exception {
        String crossCouponBody = objectMapper.writeValueAsString(Map.of(
                "userId", "user_idem",
                "lat", 23.1320,
                "lng", 113.3245,
                "radiusKm", 5.0,
                "idempotencyKey", "idem-key-1001"
        ));
        mockMvc.perform(post("/api/consumer/coupons/" + couponIds.get(1) + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(crossCouponBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    @Order(16)
    void testMultiThreadedConcurrentRedeem() throws Exception {
        String claimBody = objectMapper.writeValueAsString(Map.of(
                "userId", "user_conc_redeem",
                "lat", 23.1320,
                "lng", 113.3245,
                "radiusKm", 5.0,
                "idempotencyKey", "redeem-setup-key"
        ));
        MvcResult claimRes = mockMvc.perform(post("/api/consumer/coupons/" + couponIds.get(1) + "/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(claimBody))
                .andExpect(status().isOk())
                .andReturn();
        long userCouponId = objectMapper.readTree(claimRes.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    int httpStatus = mockMvc.perform(post("/api/consumer/my-coupons/" + userCouponId + "/use")
                                    .param("userId", "user_conc_redeem"))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                    if (httpStatus == 200) {
                        successCount.incrementAndGet();
                    } else {
                        failCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failCount.incrementAndGet();
                }
            }));
        }

        ready.await();
        start.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertEquals(1, successCount.get(), "Exactly 1 concurrent redeem request should succeed");
        assertEquals(9, failCount.get(), "Remaining 9 concurrent redeem requests must fail");

        mockMvc.perform(get("/api/consumer/my-coupons").param("userId", "user_conc_redeem"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("USED"));
    }

    @Test
    @Order(17)
    void testStoreAndProductOptimisticLocking() throws Exception {
        String storeBody = objectMapper.writeValueAsString(Map.of(
                "name", "版本校验临时门店",
                "address", "天河区临时测试路1号",
                "city", "广州市",
                "lat", 23.1300,
                "lng", 113.3200,
                "status", "ACTIVE"
        ));
        MvcResult storeRes = mockMvc.perform(post("/api/admin/stores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(storeBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(0))
                .andReturn();
        long tempStoreId = objectMapper.readTree(storeRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        // Missing version on PUT store -> 400
        mockMvc.perform(put("/api/admin/stores/" + tempStoreId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(storeBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // Valid version=0 -> 200 & version=1
        String storeUpdate0 = objectMapper.writeValueAsString(Map.of(
                "name", "版本校验临时门店-v1",
                "address", "天河区临时测试路1号",
                "city", "广州市",
                "lat", 23.1300,
                "lng", 113.3200,
                "status", "ACTIVE",
                "version", 0
        ));
        mockMvc.perform(put("/api/admin/stores/" + tempStoreId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(storeUpdate0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(1));

        // Stale version=0 on PUT store -> 409
        mockMvc.perform(put("/api/admin/stores/" + tempStoreId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(storeUpdate0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        // Stale version=0 on PATCH store status -> 409, valid version=1 -> 200 & version=2
        mockMvc.perform(patch("/api/admin/stores/" + tempStoreId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\",\"version\":0}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        mockMvc.perform(patch("/api/admin/stores/" + tempStoreId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\",\"version\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(2));

        mockMvc.perform(delete("/api/admin/stores/" + tempStoreId))
                .andExpect(status().isOk());

        // Product optimistic locking check
        String prodBody = objectMapper.writeValueAsString(Map.of(
                "name", "版本校验临时商品",
                "sku", "SKU-VER-01",
                "category", "广式茶饮",
                "price", 18.0,
                "status", "ACTIVE"
        ));
        MvcResult prodRes = mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prodBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(0))
                .andReturn();
        long tempProdId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        mockMvc.perform(put("/api/admin/products/" + tempProdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prodBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        String prodUpdate0 = objectMapper.writeValueAsString(Map.of(
                "name", "版本校验临时商品-v1",
                "sku", "SKU-VER-01",
                "category", "广式茶饮",
                "price", 19.0,
                "status", "ACTIVE",
                "version", 0
        ));
        mockMvc.perform(put("/api/admin/products/" + tempProdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prodUpdate0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(1));

        mockMvc.perform(put("/api/admin/products/" + tempProdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prodUpdate0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        mockMvc.perform(patch("/api/admin/products/" + tempProdId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\",\"version\":0}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));

        mockMvc.perform(patch("/api/admin/products/" + tempProdId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\",\"version\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(2));

        mockMvc.perform(delete("/api/admin/products/" + tempProdId))
                .andExpect(status().isOk());
    }
}
