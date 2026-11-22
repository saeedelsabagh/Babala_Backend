package com.babala.backend;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@EnabledIfEnvironmentVariable(named="BABALA_TEST_MYSQL_URL",matches=".+")
class LocalMySqlApiIntegrationTest extends SaasApiIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",()->System.getenv("BABALA_TEST_MYSQL_URL"));
        registry.add("spring.datasource.username",()->System.getenv().getOrDefault("BABALA_TEST_MYSQL_USER","root"));
        registry.add("spring.datasource.password",()->System.getenv().getOrDefault("BABALA_TEST_MYSQL_PASSWORD",""));
        registry.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");
        registry.add("spring.flyway.enabled",()->"true");
        registry.add("spring.jpa.hibernate.ddl-auto",()->"validate");
    }
    @Test void databaseRejectsNegativeStockAndCrossMerchantCategories() throws Exception {
        long id=product(merchantA,"Constraints","5").path("id").asLong();
        var negative=assertThrows(org.springframework.dao.DataAccessException.class,()->jdbc.update("UPDATE merchant_stock SET quantity=-1 WHERE product_id=?",id));
        assertEquals(3819,((java.sql.SQLException)negative.getMostSpecificCause()).getErrorCode());
        long category=body(send(post("/api/merchant/categories"),merchantB,Map.of("name","Foreign category","active",true)).andExpect(status().isCreated()).andReturn()).path("id").asLong();
        assertThrows(DataIntegrityViolationException.class,()->jdbc.update("UPDATE products SET category_id=? WHERE id=?",category,id));
    }
    @Test void statisticsRespectCairoMidnightInsteadOfUtcMidnight() throws Exception {
        long productId=product(merchantA,"Timezone","10").path("id").asLong();
        long id=order(productId,"PICKUP",null).path("order").path("id").asLong();
        var today=java.time.LocalDate.now(java.time.ZoneId.of("Africa/Cairo"));
        var saturday=today.minusDays((today.getDayOfWeek().getValue()+1)%7);
        var boundary=saturday.atStartOfDay(java.time.ZoneId.of("Africa/Cairo")).toInstant();
        var format=java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String beforeUtc=format.format(java.time.LocalDateTime.ofInstant(boundary.minusSeconds(1800),java.time.ZoneOffset.UTC));
        String afterUtc=format.format(java.time.LocalDateTime.ofInstant(boundary.plusSeconds(1800),java.time.ZoneOffset.UTC));
        jdbc.update("UPDATE orders SET created_at='"+beforeUtc+"' WHERE id=?",id);
        long before=body(send(get("/api/merchant/dashboard/statistics"),merchantA,null).andExpect(status().isOk()).andReturn()).path("buckets").get(0).path("count").asLong();
        jdbc.update("UPDATE orders SET created_at='"+afterUtc+"' WHERE id=?",id);
        long after=body(send(get("/api/merchant/dashboard/statistics"),merchantA,null).andExpect(status().isOk()).andReturn()).path("buckets").get(0).path("count").asLong();
        assertEquals(before+1,after);
    }
    @Test void simultaneousDispatchCreatesOnlyOneActiveDeliveryRequest() throws Exception {
        merchantSettings(merchantB,Map.of("offersDelivery",true));
        var pool=Executors.newFixedThreadPool(2);var ready=new CountDownLatch(2);var start=new CountDownLatch(1);
        try {
            long productId=product(merchantA,"Concurrent courier","10").path("id").asLong();
            long orderId=order(productId,"PICKUP",null).path("order").path("id").asLong();
            var payload=Map.of("deliveryMerchantId",merchantBId,"destination","Synthetic concurrency address");
            Callable<Integer> dispatch=()->{ready.countDown();start.await();return send(post("/api/merchant/orders/"+orderId+"/delivery-requests"),merchantA,payload).andReturn().getResponse().getStatus();};
            var first=pool.submit(dispatch);var second=pool.submit(dispatch);assertTrue(ready.await(10,TimeUnit.SECONDS));start.countDown();
            var statuses=new ArrayList<>(List.of(first.get(30,TimeUnit.SECONDS),second.get(30,TimeUnit.SECONDS)));Collections.sort(statuses);
            assertEquals(List.of(201,409),statuses);
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM delivery_requests WHERE order_id=? AND status IN ('PENDING','ACCEPTED')",Integer.class,orderId));
        } finally {pool.shutdownNow();merchantSettings(merchantB,Map.of("offersDelivery",false));}
    }
    @Test void simultaneousCustomersCannotOversellStock() throws Exception {
        long id=product(merchantA,"Last item","1").path("id").asLong();
        var payload=Map.of("merchantId",merchantAId,"fulfillmentType","PICKUP","items",List.of(Map.of("productId",id,"quantity",1)));
        var ready=new CountDownLatch(2);var start=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);
        try {
            var first=pool.submit(()->{ready.countDown();start.await();return send(post("/api/customer/orders"),customer,payload).andReturn().getResponse().getStatus();});
            var second=pool.submit(()->{ready.countDown();start.await();return send(post("/api/customer/orders"),otherCustomer,payload).andReturn().getResponse().getStatus();});
            assertTrue(ready.await(10,TimeUnit.SECONDS));start.countDown();
            var codes=new ArrayList<>(List.of(first.get(20,TimeUnit.SECONDS),second.get(20,TimeUnit.SECONDS)));Collections.sort(codes);
            assertEquals(List.of(201,400),codes);
            assertEquals(0,stocks.findByProductIdAndMerchantId(id,merchantAId).orElseThrow().getQuantity().signum());
        } finally { pool.shutdownNow(); }
    }
}
