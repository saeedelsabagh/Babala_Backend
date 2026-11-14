package com.babala.backend;

import com.babala.backend.repository.*;
import com.babala.backend.security.SessionCookie;
import tools.jackson.databind.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.http.MediaType;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:saas;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SaasApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired MerchantStockRepository stocks;
    @Autowired OrderRepository orders;
    Cookie merchantA,merchantB,customer,otherCustomer;
    long merchantAId,merchantBId,customerId,otherCustomerId;

 @org.springframework.test.context.DynamicPropertySource
 static void testJwt(org.springframework.test.context.DynamicPropertyRegistry registry) { registry.add("app.security.jwt-secret",TestSecrets::jwtSecret); }
    @BeforeAll void accounts() throws Exception {
        JsonNode first=registerMerchant("owner-a@example.test","01010000001","Company A");
        JsonNode second=registerMerchant("owner-b@example.test","01010000002","Company B");
        merchantAId=first.path("merchantId").asLong();merchantBId=second.path("merchantId").asLong();
        customerId=registerCustomer("customer@example.test","01010000003").path("customerId").asLong();
        otherCustomerId=registerCustomer("other@example.test","01010000004").path("customerId").asLong();
        merchantA=login("owner-a@example.test");merchantB=login("01010000002");
        customer=login("customer@example.test");otherCustomer=login("other@example.test");
    }
    Map<String,Object> account(String email,String phone) {
        return Map.of("email",email,"phone",phone,"fullName","Full Customer Name","password",TestSecrets.password(), "address",Map.of("addressName","Home","governorate","Cairo","city","Nasr City","street","Street 1 building 2"));
    }
    JsonNode registerCustomer(String email,String phone) throws Exception {
        return body(mvc.perform(post("/api/auth/register/customer").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(account(email,phone)))).andExpect(status().isCreated()).andReturn());
    }
    JsonNode registerMerchant(String email,String phone,String name) throws Exception {
        return body(mvc.perform(post("/api/auth/register/merchant").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("account",account(email,phone),"businessName",name)))).andExpect(status().isCreated()).andReturn());
    }
    Cookie login(String identifier) throws Exception {
        var result=mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("identifier",identifier,"password",TestSecrets.password())))).andExpect(status().isOk()).andReturn();
        String header=result.getResponse().getHeader("Set-Cookie");
        assertNotNull(header);assertTrue(header.contains("HttpOnly"));
        return new Cookie(SessionCookie.NAME,header.split(";",2)[0].substring((SessionCookie.NAME+"=").length()));
    }
    ResultActions send(MockHttpServletRequestBuilder request,Cookie cookie,Object payload) throws Exception {
        request.with(csrf()).contentType(MediaType.APPLICATION_JSON);
        if(cookie!=null)request.cookie(cookie);
        if(payload!=null)request.content(json.writeValueAsString(payload));
        return mvc.perform(request);
    }
    JsonNode body(MvcResult result) throws Exception { return json.readTree(result.getResponse().getContentAsString()); }
    JsonNode product(Cookie merchant,String name,String quantity) throws Exception {
        return body(send(post("/api/merchant/products"),merchant,Map.of("name",name+UUID.randomUUID(),"unitName","kg","price", "12.50","initialQuantity",quantity)).andExpect(status().isCreated()).andReturn());
    }
    JsonNode order(long productId,String type,String address) throws Exception {
        var payload=new HashMap<String,Object>();payload.put("merchantId",merchantAId);payload.put("fulfillmentType",type);
        payload.put("items",List.of(Map.of("productId",productId,"quantity","2")));
        if(address!=null)payload.put("shippingAddress",address);
        return body(send(post("/api/customer/orders"),customer,payload).andExpect(status().isCreated()).andReturn());
    }
    @Test void addressDefaultIsExplicitAndForeignAddressesStayPrivate() throws Exception {
        JsonNode original=body(send(get("/api/customer/addresses/default"),customer,null).andExpect(status().isOk()).andReturn());
        JsonNode added=body(send(post("/api/customer/addresses"),customer,Map.of("addressName","Second","governorate","Cairo","city","Maadi","street","Second address")).andExpect(status().isCreated()).andReturn());
        send(get("/api/customer/addresses/default"),customer,null).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(original.path("id").asInt()));
        send(delete("/api/customer/addresses/"+added.path("id").asLong()),otherCustomer,null).andExpect(status().isNotFound());
        send(patch("/api/customer/addresses/"+added.path("id").asLong()+"/default"),customer,null).andExpect(status().isNoContent());
        send(get("/api/customer/addresses/default"),customer,null).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(added.path("id").asInt()));
        send(patch("/api/customer/addresses/"+original.path("id").asLong()+"/default"),customer,null).andExpect(status().isNoContent());
        send(delete("/api/customer/addresses/"+added.path("id").asLong()),customer,null).andExpect(status().isNoContent());
    }
    @Test void disablingAccountInvalidatesExistingJwtImmediately() throws Exception {
        var user=users.findByEmail("other@example.test").orElseThrow();
        user.setActive(false);users.saveAndFlush(user);
        try { send(get("/api/auth/me"),otherCustomer,null).andExpect(status().isUnauthorized()); }
        finally { user.setActive(true);users.saveAndFlush(user); }
        send(get("/api/auth/me"),otherCustomer,null).andExpect(status().isOk());
    }
    @Test void registrationAndSecurity() throws Exception {
        assertNotEquals(TestSecrets.password(),users.findByEmail("customer@example.test").orElseThrow().getPassword());
        assertTrue(users.findByEmail("customer@example.test").orElseThrow().getPassword().startsWith("$2"));
        mvc.perform(get("/api/merchant/orders")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}" )).andExpect(status().isForbidden());
        send(get("/api/merchant/orders"),customer,null).andExpect(status().isForbidden());
        send(post("/api/auth/login"),null,Map.of("identifier","customer@example.test","password","wrong")).andExpect(status().isUnauthorized());
        send(post("/api/auth/register/customer"),null,account("customer@example.test","01010000009")).andExpect(status().isConflict());
        JsonNode me=body(send(get("/api/auth/me"),merchantA,null).andExpect(status().isOk()).andReturn());
        assertTrue(me.path("merchantCode").asText().startsWith("BABA-"));
        send(get("/api/merchants/code/"+me.path("merchantCode").asText()),customer,null).andExpect(status().isOk());
    }
    @Test void paginationTenantIsolationAndSettingsCache() throws Exception {
        JsonNode product=product(merchantA,"Scoped", "10");long id=product.path("id").asLong();
        JsonNode page=body(send(get("/api/merchants/"+merchantAId+"/products?size=1&page=0"),customer,null).andExpect(status().isOk()).andReturn());
        assertEquals(1,page.path("size").asInt());assertTrue(page.path("totalElements").asLong()>=1);
        send(get("/api/merchants/"+merchantAId+"/products?size=101"),customer,null).andExpect(status().isBadRequest());
        send(put("/api/merchant/products/"+id+"/stock"),merchantB,Map.of("quantity",1,"version",0)).andExpect(status().isNotFound());
        send(put("/api/merchant/products/"+id+"/stock"),merchantA,Map.of("quantity",9,"version",99)).andExpect(status().isConflict());
        // Prime the cache, change visibility, and verify the very next request is fresh.
        send(get("/api/merchants/"+merchantAId+"/settings"),customer,null).andExpect(status().isOk());
        var hidden=Map.of("acceptsOrders",true,"allowsShipping",true,"allowsPickup",true,"showProductPrices",false,"showProductQuantities",false);
        send(put("/api/merchant/settings"),merchantA,hidden).andExpect(status().isOk());
        JsonNode hiddenProducts=body(send(get("/api/merchants/"+merchantAId+"/products"),customer,null).andExpect(status().isOk()).andReturn());
        assertTrue(hiddenProducts.path("content").get(0).path("price").isNull());assertTrue(hiddenProducts.path("content").get(0).path("quantity").isNull());
        JsonNode ownerProducts=body(send(get("/api/merchants/"+merchantAId+"/products"),merchantA,null).andExpect(status().isOk()).andReturn());
        assertFalse(ownerProducts.path("content").get(0).path("price").isNull());
        send(put("/api/merchant/settings"),merchantA,Map.of("acceptsOrders",true,"allowsShipping",true,"allowsPickup",true,"showProductPrices",true,"showProductQuantities",true)).andExpect(status().isOk());
    }
    @Test void orderCreationUsesServerPricesAndCancellationRestoresStockOnce() throws Exception {
        long productId=product(merchantA,"Cancel", "10").path("id").asLong();
        JsonNode created=order(productId,"PICKUP",null);long id=created.path("order").path("id").asLong();
        assertEquals(0,new BigDecimal(created.path("order").path("totalAmount").asText()).compareTo(new BigDecimal("25.00")));
        assertEquals(0,stocks.findByProductIdAndMerchantId(productId,merchantAId).orElseThrow().getQuantity().compareTo(new BigDecimal("8")));
        send(get("/api/orders/"+id),merchantB,null).andExpect(status().isNotFound());
        send(get("/api/orders/"+id),otherCustomer,null).andExpect(status().isNotFound());
        send(post("/api/customer/orders/"+id+"/cancel"),customer,Map.of("version",created.path("order").path("version").asLong())).andExpect(status().isOk());
        assertEquals(0,stocks.findByProductIdAndMerchantId(productId,merchantAId).orElseThrow().getQuantity().compareTo(new BigDecimal("10")));
        send(post("/api/customer/orders/"+id+"/cancel"),customer,Map.of("version",0)).andExpect(status().isConflict());
        assertEquals(0,stocks.findByProductIdAndMerchantId(productId,merchantAId).orElseThrow().getQuantity().compareTo(new BigDecimal("10")));
        send(get("/api/merchant/customers/"+customerId),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.customer.email").value("customer@example.test"));
        send(get("/api/merchant/customers/"+customerId),merchantB,null).andExpect(status().isForbidden());
    }
    @Test void invalidOrdersRollBackAndCannotImpersonateCustomers() throws Exception {
        long productId=product(merchantA,"Rollback", "1").path("id").asLong();
        long before=orders.count();
        var payload=new HashMap<String,Object>();payload.put("merchantId",merchantAId);payload.put("fulfillmentType","PICKUP");payload.put("items",List.of(Map.of("productId",productId,"quantity",2)));
        send(post("/api/customer/orders"),customer,payload).andExpect(status().isBadRequest());assertEquals(before,orders.count());
        payload.put("customerId",otherCustomerId);send(post("/api/customer/orders"),customer,payload).andExpect(status().isForbidden());
        payload.remove("customerId");payload.put("fulfillmentType","SHIPPING");send(post("/api/customer/orders"),customer,payload).andExpect(status().isBadRequest());
        long foreign=product(merchantB,"Foreign", "10").path("id").asLong();payload.put("fulfillmentType","PICKUP");payload.put("items",List.of(Map.of("productId",foreign,"quantity",1)));
        send(post("/api/customer/orders"),customer,payload).andExpect(status().isNotFound());assertEquals(before,orders.count());
    }
    @Test void shippingStatusHistoryAndComplaintsAreTenantScoped() throws Exception {
        long productId=product(merchantA,"Shipping", "10").path("id").asLong();JsonNode created=order(productId,"SHIPPING","Cairo Street 5 building 8");
        assertTrue(created.path("shippingAddress").asText().contains("Cairo Street 5"));long id=created.path("order").path("id").asLong();
        JsonNode preparing=body(send(patch("/api/merchant/orders/"+id+"/status"),merchantA,Map.of("status","PREPARING","version",created.path("order").path("version").asLong())).andExpect(status().isOk()).andReturn());
        send(patch("/api/merchant/orders/"+id+"/status"),merchantA,Map.of("status","SHIPPED","version",created.path("order").path("version").asLong())).andExpect(status().isConflict());
        send(patch("/api/merchant/orders/"+id+"/status"),merchantA,Map.of("status","SHIPPED","version",preparing.path("order").path("version").asLong())).andExpect(status().isOk());
        send(get("/api/merchant/shipments"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
        send(get("/api/orders/"+id+"/history"),customer,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(3));
        JsonNode complaint=body(send(post("/api/complaints"),customer,Map.of("merchantId",merchantAId,"subject","Delivery issue","message","Please follow up")).andExpect(status().isCreated()).andReturn());
        long complaintId=complaint.path("id").asLong();
        send(patch("/api/complaints/"+complaintId+"/status"),merchantB,Map.of("status","RESOLVED","version",0)).andExpect(status().isNotFound());
        send(patch("/api/complaints/"+complaintId+"/status"),merchantA,Map.of("status","RESOLVED","version",0)).andExpect(status().isOk());
        send(patch("/api/complaints/"+complaintId+"/status"),merchantA,Map.of("status","OPEN","version",0)).andExpect(status().isConflict());
        send(get("/api/notifications/unread-count"),customer,null).andExpect(status().isOk()).andExpect(jsonPath("$.count").value(org.hamcrest.Matchers.greaterThan(0)));
    }
    @Test void handoffViewsFilterBeforePaginationAndKeepTenantIsolation() throws Exception {
        long productId=product(merchantA,"Handoff","20").path("id").asLong();
        for(String type:List.of("PICKUP","SHIPPING")) {
            JsonNode detail=order(productId,type,type.equals("SHIPPING")?"Test shipping address":null);
            long id=detail.path("order").path("id").asLong();
            String number=detail.path("order").path("orderNumber").asText();
            send(get("/api/merchant/orders?view=ACTIVE&query="+number+"&size=1"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
            for(String state:List.of("PREPARING",type.equals("PICKUP")?"READY_FOR_PICKUP":"SHIPPED",type.equals("PICKUP")?"COMPLETED":"DELIVERED")) {
                detail=body(send(patch("/api/merchant/orders/"+id+"/status"),merchantA,Map.of("status",state,"version",detail.path("order").path("version").asLong())).andExpect(status().isOk()).andReturn());
                if(!state.equals("PREPARING")) {
                    send(get("/api/merchant/orders?view=ACTIVE&query="+number),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
                    send(get("/api/merchant/orders?view="+type+"&query="+number+"&size=1"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content.length()").value(1));
                    send(get("/api/merchant/orders?view="+(type.equals("PICKUP")?"SHIPPING":"PICKUP")+"&query="+number),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
                    send(get("/api/merchant/orders?view="+type+"&query="+number),merchantB,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
                }
            }
        }
        send(get("/api/merchant/orders?view=UNKNOWN"),merchantA,null).andExpect(status().isBadRequest());
    }
    @Test void unavailableProductsStayVisibleButCannotBeOrdered() throws Exception {
        var item=product(merchantA,"Unavailable","5");long id=item.path("id").asLong();
        send(put("/api/merchant/products/"+id),merchantA,Map.of("name",item.path("name").asText(),"unitName","kg","price","12.50","available",false)).andExpect(status().isOk());
        send(get("/api/merchants/"+merchantAId+"/products?query="+item.path("name").asText()+"&size=1"),customer,null)
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].available").value(false));
        send(post("/api/customer/orders"),customer,Map.of("merchantId",merchantAId,"fulfillmentType","PICKUP","items",List.of(Map.of("productId",id,"quantity",1)))).andExpect(status().isBadRequest());
        assertEquals(0,stocks.findByProductIdAndMerchantId(id,merchantAId).orElseThrow().getQuantity().compareTo(new BigDecimal("5")));
    }
    @Test void dashboardHasBoundedDailyAndMonthlyAggregation() throws Exception {
        send(get("/api/merchant/dashboard/statistics?view=daily"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.buckets.length()").value(7));
        send(get("/api/merchant/dashboard/statistics?view=monthly&offset=-1"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.buckets.length()").value(12));
        send(get("/api/merchant/dashboard/statistics?offset=999"),merchantA,null).andExpect(status().isBadRequest());
    }
    @Test void logoutRevokesTheActualJwtAndTamperedTokensFail() throws Exception {
        Cookie token=login("customer@example.test");send(post("/api/auth/logout"),token,null).andExpect(status().isNoContent());
        send(get("/api/auth/me"),token,null).andExpect(status().isUnauthorized());
        send(get("/api/auth/me"),new Cookie(SessionCookie.NAME,customer.getValue()+"broken"),null).andExpect(status().isUnauthorized());
        send(get("/api/auth/me"),customer,null).andExpect(status().isOk());
    }
}
