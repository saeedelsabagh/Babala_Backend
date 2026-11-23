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
    @Autowired ShipmentRepository shipmentRecords;
    Cookie merchantA,merchantB,merchantC,customer,otherCustomer;
    long merchantAId,merchantBId,customerId,otherCustomerId;

 @org.springframework.test.context.DynamicPropertySource
 static void testJwt(org.springframework.test.context.DynamicPropertyRegistry registry) { registry.add("app.security.jwt-secret",TestSecrets::jwtSecret); }
    @BeforeAll void accounts() throws Exception {
        JsonNode first=registerMerchant("owner-a@example.test","01010000001","Company A");
        JsonNode second=registerMerchant("owner-b@example.test","01010000002","Company B");
        merchantAId=first.path("merchantId").asLong();merchantBId=second.path("merchantId").asLong();
        customerId=registerCustomer("customer@example.test","01010000003").path("customerId").asLong();
        otherCustomerId=registerCustomer("other@example.test","01010000004").path("customerId").asLong();
        registerMerchant("owner-c@example.test","01010000005","Company C");
        merchantA=login("owner-a@example.test");merchantB=login("01010000002");
        customer=login("customer@example.test");otherCustomer=login("other@example.test");
        merchantC=login("owner-c@example.test");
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
    @Test void confirmedReceiptsAreExcludedFromUnprintedInboxAndRemainPrivate() throws Exception {
        var created=order(product(merchantA,"Receipt", "10").path("id").asLong(),"PICKUP",null).path("order");
        long id=created.path("id").asLong();String number=created.path("orderNumber").asText();
        var receipt=Map.of("kind","ORDER","sourceId",id);
        send(get("/api/merchant/orders/inbox").param("query",number).param("unprinted","true"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        send(post("/api/merchant/orders/printed"),merchantB,receipt).andExpect(status().isNotFound());
        send(post("/api/merchant/orders/printed"),customer,receipt).andExpect(status().isForbidden());
        send(post("/api/merchant/orders/printed"),merchantA,receipt).andExpect(status().isNoContent());
        send(post("/api/merchant/orders/printed"),merchantA,receipt).andExpect(status().isNoContent());
        send(get("/api/merchant/orders/inbox").param("query",number).param("unprinted","true"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        send(get("/api/merchant/orders/inbox").param("query",number),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
    }
    @Test void sharedMobileAllowsDifferentAccountsButRequiresEmailLogin() throws Exception {
        String suffix=UUID.randomUUID().toString();String phone="01019999991";
        String first="shared-customer-"+suffix+"@example.test",second="shared-merchant-"+suffix+"@example.test";
        registerCustomer(first,phone);registerMerchant(second,phone,"Shared mobile merchant");
        send(get("/api/auth/me"),login(first),null).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(first));
        send(get("/api/auth/me"),login(second),null).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(second));
        send(post("/api/auth/login"),null,Map.of("identifier",phone,"password",TestSecrets.password())).andExpect(status().isUnauthorized());
        send(post("/api/auth/register/customer"),null,account(first,"01019999992")).andExpect(status().isConflict());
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
    @Test void publicStoreShowsOnlyPublicDataAndRespectsVisibility() throws Exception {
        String code=body(send(get("/api/auth/me"),merchantA,null).andExpect(status().isOk()).andReturn()).path("merchantCode").asText();
        product(merchantA,"Public QR product","10");
        var store=body(mvc.perform(get("/api/public/stores/"+code)).andExpect(status().isOk()).andReturn());
        assertEquals(merchantAId,store.path("id").asLong());assertFalse(store.has("bankAccount"));assertFalse(store.has("email"));
        send(put("/api/merchant/settings"),merchantA,Map.of("acceptsOrders",true,"allowsShipping",true,"allowsPickup",true,"showProductPrices",false,"showProductQuantities",false)).andExpect(status().isOk());
        var page=body(mvc.perform(get("/api/public/stores/"+code+"/products?size=1")).andExpect(status().isOk()).andReturn());
        assertEquals(1,page.path("size").asInt());assertTrue(page.path("content").get(0).path("price").isNull());assertTrue(page.path("content").get(0).path("quantity").isNull());
        mvc.perform(get("/api/public/stores/unknown")).andExpect(status().isNotFound());
        mvc.perform(get("/api/merchant/orders")).andExpect(status().isUnauthorized());
        send(put("/api/merchant/settings"),merchantA,Map.of("acceptsOrders",true,"allowsShipping",true,"allowsPickup",true,"showProductPrices",true,"showProductQuantities",true)).andExpect(status().isOk());
    }
    @Test void guestCheckoutAndRequiredLoginPolicy() throws Exception {
        long userCount=users.count();
        String code=body(send(get("/api/auth/me"),merchantA,null).andExpect(status().isOk()).andReturn()).path("merchantCode").asText();
        long productId=product(merchantA,"Guest checkout","10").path("id").asLong();
        var input=Map.of("name","Guest Visitor","phone","01012345678","requestId",UUID.randomUUID().toString(),"order",Map.of("merchantId",merchantAId,"fulfillmentType","SHIPPING","shippingAddress","Cairo Guest Street","items",List.of(Map.of("productId",productId,"quantity",2))));
        String path="/api/public/stores/"+code+"/orders";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input))).andExpect(status().isForbidden());
        var result=body(send(post(path),null,input).andExpect(status().isCreated()).andReturn());
        var again=body(send(post(path),null,input).andExpect(status().isCreated()).andReturn());assertEquals(result.path("orderNumber"),again.path("orderNumber"));assertEquals(userCount,users.count());
        var row=orders.findAll().stream().filter(o->o.getOrderNumber().equals(result.path("orderNumber").asText())).findFirst().orElseThrow();
        var detail=body(send(get("/api/orders/"+row.getId()),merchantA,null).andExpect(status().isOk()).andReturn());assertEquals("01012345678",detail.path("order").path("phone").asText());assertTrue(detail.path("shippingAddress").asText().contains("Guest Street"));
        send(get("/api/merchant/customers?query=Guest"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        send(put("/api/merchant/settings"),merchantA,Map.of("acceptsOrders",true,"allowsShipping",true,"allowsPickup",true,"showProductPrices",true,"showProductQuantities",true,"requiresLogin",true)).andExpect(status().isOk());
        var next=new HashMap<String,Object>(input);next.put("requestId",UUID.randomUUID().toString());send(post(path),null,next).andExpect(status().isBadRequest());
        order(productId,"PICKUP",null);
        assertEquals(0,stocks.findByProductIdAndMerchantId(productId,merchantAId).orElseThrow().getQuantity().compareTo(new BigDecimal("6")));
        send(put("/api/merchant/settings"),merchantA,Map.of("acceptsOrders",true,"allowsShipping",true,"allowsPickup",true,"showProductPrices",true,"showProductQuantities",true,"requiresLogin",false)).andExpect(status().isOk());
    }
    @Test void dineInSupportsOptionalTableAndKitchenWorkflow() throws Exception {
        long productId=product(merchantA,"Kitchen","20").path("id").asLong();
        var input=new HashMap<String,Object>(Map.of("merchantId",merchantAId,"fulfillmentType","DINE_IN","tableNumber","T-12","items",List.of(Map.of("productId",productId,"quantity",1))));
        var created=body(send(post("/api/customer/orders"),customer,input).andExpect(status().isCreated()).andReturn());
        assertEquals("T-12",created.path("order").path("tableNumber").asText());assertTrue(created.path("shippingAddress").isNull());
        long id=created.path("order").path("id").asLong();
        var ready=body(send(patch("/api/merchant/orders/"+id+"/status"),merchantA,Map.of("status","READY_FOR_PICKUP","version",created.path("order").path("version").asLong())).andExpect(status().isOk()).andReturn());
        send(get("/api/merchant/orders/inbox?query="+created.path("order").path("orderNumber").asText()),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        send(patch("/api/merchant/orders/"+id+"/status"),merchantA,Map.of("status","COMPLETED","version",ready.path("order").path("version").asLong())).andExpect(status().isOk());
        input.remove("tableNumber");send(post("/api/customer/orders"),customer,input).andExpect(status().isCreated());
        String code=body(send(get("/api/auth/me"),merchantA,null).andExpect(status().isOk()).andReturn()).path("merchantCode").asText();
        input.put("tableNumber","7");send(post("/api/public/stores/"+code+"/orders"),null,Map.of("name","Dine Guest","phone","01012345678","requestId",UUID.randomUUID().toString(),"order",input)).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("NEW"));
        input.put("shippingAddress","Unexpected address");send(post("/api/customer/orders"),customer,input).andExpect(status().isBadRequest());input.remove("shippingAddress");
        input.put("fulfillmentType","PICKUP");send(post("/api/customer/orders"),customer,input).andExpect(status().isBadRequest());
    }
    @Test void shippingFeesAreSnapshottedEditableBeforeDispatchAndIncludedInCollection() throws Exception {
        var policy=new HashMap<String,Object>(Map.of("acceptsOrders",true,"allowsShipping",true,"allowsPickup",true,"showProductPrices",true,"showProductQuantities",true,"shippingFee","10.00"));
        merchantSettings(merchantB,Map.of("offersDelivery",true));
        try {
            send(put("/api/merchant/settings"),merchantA,policy).andExpect(status().isOk());
            long productId=product(merchantA,"Shipping invoice","30").path("id").asLong();
            var shipping=order(productId,"SHIPPING","Invoice test address");long id=shipping.path("order").path("id").asLong();
            assertEquals(0,new BigDecimal(shipping.path("order").path("totalAmount").asText()).compareTo(new BigDecimal("35.00")));
            assertEquals(0,new BigDecimal(shipping.path("shippingFee").asText()).compareTo(new BigDecimal("10.00")));
            for(String type:List.of("PICKUP","DINE_IN")){
                var pickup=order(productId,type,null);assertEquals(0,new BigDecimal(pickup.path("shippingFee").asText()).signum());
                assertEquals(0,new BigDecimal(pickup.path("order").path("totalAmount").asText()).compareTo(new BigDecimal("25.00")));
            }
            policy.put("shippingFee","20.00");send(put("/api/merchant/settings"),merchantA,policy).andExpect(status().isOk());
            send(get("/api/orders/"+id),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.shippingFee").value(10.0));
            var update=Map.of("shippingFee","7.50","version",shipping.path("order").path("version").asLong());
            send(patch("/api/merchant/orders/"+id+"/shipping-fee"),merchantB,update).andExpect(status().isNotFound());
            send(patch("/api/merchant/orders/"+id+"/shipping-fee"),customer,update).andExpect(status().isForbidden());
            var changed=body(send(patch("/api/merchant/orders/"+id+"/shipping-fee"),merchantA,update).andExpect(status().isOk()).andReturn());
            assertEquals(0,new BigDecimal(changed.path("order").path("totalAmount").asText()).compareTo(new BigDecimal("32.50")));
            send(patch("/api/merchant/orders/"+id+"/shipping-fee"),merchantA,update).andExpect(status().isConflict());
            send(patch("/api/merchant/orders/"+id+"/shipping-fee"),merchantA,Map.of("shippingFee","-1","version",changed.path("order").path("version").asLong())).andExpect(status().isBadRequest());
            var delivery=body(send(post("/api/merchant/orders/"+id+"/delivery-requests"),merchantA,Map.of("deliveryMerchantId",merchantBId,"destination","Invoice destination")).andExpect(status().isCreated()).andReturn());
            assertEquals(0,new BigDecimal(delivery.path("collectionAmount").asText()).compareTo(new BigDecimal("32.50")));
            send(get("/api/merchant/orders/inbox?query="+shipping.path("order").path("orderNumber").asText()),merchantB,null).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].delivery.collectionAmount").value(32.5));
            send(patch("/api/merchant/orders/"+id+"/shipping-fee"),merchantA,Map.of("shippingFee","3","version",changed.path("order").path("version").asLong())).andExpect(status().isBadRequest());
        } finally {
            policy.put("shippingFee",0);send(put("/api/merchant/settings"),merchantA,policy).andExpect(status().isOk());
            merchantSettings(merchantB,Map.of("offersDelivery",false));
        }
    }
    @Test void deliveryOfficeCanForwardWithoutDuplicatingOrdersOrChangingCollection() throws Exception {
        merchantSettings(merchantB,Map.of("offersDelivery",true));merchantSettings(merchantC,Map.of("offersDelivery",true));
        try {
            long officeC=body(send(get("/api/auth/me"),merchantC,null).andExpect(status().isOk()).andReturn()).path("merchantId").asLong();
            long productId=product(merchantA,"Forwarded parcel","10").path("id").asLong();
            var detail=order(productId,"SHIPPING","Original address");long orderId=detail.path("order").path("id").asLong();
            String number=detail.path("order").path("orderNumber").asText();
            var request=body(send(post("/api/merchant/orders/"+orderId+"/delivery-requests"),merchantA,Map.of("deliveryMerchantId",merchantBId,"destination","Original address")).andExpect(status().isCreated()).andReturn());
            long id=request.path("id").asLong();var forward=new HashMap<String,Object>(Map.of("deliveryMerchantId",officeC,"destination","Forward destination","version",request.path("version").asLong()));
            send(post("/api/merchant/delivery-requests/"+id+"/forward"),customer,forward).andExpect(status().isForbidden());
            send(post("/api/merchant/delivery-requests/"+id+"/forward"),merchantA,forward).andExpect(status().isNotFound());
            forward.put("deliveryMerchantId",merchantBId);send(post("/api/merchant/delivery-requests/"+id+"/forward"),merchantB,forward).andExpect(status().isBadRequest());
            forward.put("deliveryMerchantId",officeC);var transferred=body(send(post("/api/merchant/delivery-requests/"+id+"/forward"),merchantB,forward).andExpect(status().isOk()).andReturn());
            assertEquals(id,transferred.path("id").asLong());assertEquals(request.path("collectionAmount"),transferred.path("collectionAmount"));assertEquals(request.path("pickupAddress"),transferred.path("pickupAddress"));assertEquals("Company B",transferred.path("forwardedByName").asText());
            send(get("/api/merchant/orders/inbox?query="+number),merchantB,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
            send(get("/api/merchant/orders/inbox?query="+number),merchantC,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
            send(post("/api/merchant/delivery-requests/"+id+"/forward"),merchantB,forward).andExpect(status().isNotFound());
            forward.put("deliveryMerchantId",merchantBId);forward.put("version",transferred.path("version").asLong());send(post("/api/merchant/delivery-requests/"+id+"/forward"),merchantC,forward).andExpect(status().isBadRequest());
            var accepted=body(send(patch("/api/merchant/delivery-requests/"+id+"/status"),merchantC,Map.of("status","ACCEPTED","version",transferred.path("version").asLong())).andExpect(status().isOk()).andReturn());
            send(patch("/api/merchant/delivery-requests/"+id+"/status"),merchantC,Map.of("status","COMPLETED","version",accepted.path("version").asLong())).andExpect(status().isOk());
            send(get("/api/orders/"+orderId),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.order.status").value("DELIVERED"));
            assertEquals(0,stocks.findByProductIdAndMerchantId(productId,merchantAId).orElseThrow().getQuantity().compareTo(new BigDecimal("8")));
        } finally {merchantSettings(merchantB,Map.of("offersDelivery",false));merchantSettings(merchantC,Map.of("offersDelivery",false));}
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
        assertTrue(me.path("merchantCode").asText().matches("B-[A-F0-9]{8}"));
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
        send(get("/api/merchant/customers/"+customerId),merchantC,null).andExpect(status().isForbidden());
    }
    @Test void simplifiedStagesAllowDirectSelectionAndReversalWithoutDuplicatingShipmentsOrStock() throws Exception {
        for(String type:List.of("SHIPPING","PICKUP")){
            long productId=product(merchantA,"Simple stages "+type,"10").path("id").asLong();
            var detail=order(productId,type,type.equals("SHIPPING")?"Simple stages address":null);long id=detail.path("order").path("id").asLong();
            String handoff=type.equals("SHIPPING")?"SHIPPED":"READY_FOR_PICKUP";
            for(String next:List.of(handoff,"NEW","PREPARING",handoff))detail=body(send(patch("/api/merchant/orders/"+id+"/status"),merchantA,Map.of("status",next,"version",detail.path("order").path("version").asLong())).andExpect(status().isOk()).andReturn());
            assertEquals(0,stocks.findByProductIdAndMerchantId(productId,merchantAId).orElseThrow().getQuantity().compareTo(new BigDecimal("8")));
            if(type.equals("SHIPPING"))assertEquals(com.babala.backend.entity.DeliveryStatus.SHIPPED,shipmentRecords.findByOrderId(id).orElseThrow().getDeliveryStatus());
            detail=body(send(patch("/api/merchant/orders/"+id+"/status"),merchantA,Map.of("status",type.equals("SHIPPING")?"DELIVERED":"COMPLETED","version",detail.path("order").path("version").asLong())).andExpect(status().isOk()).andReturn());
            send(patch("/api/merchant/orders/"+id+"/status"),merchantA,Map.of("status","NEW","version",detail.path("order").path("version").asLong())).andExpect(status().isBadRequest());
            var cancel=order(productId,type,type.equals("SHIPPING")?"Cancellation address":null);long cancelledId=cancel.path("order").path("id").asLong();
            cancel=body(send(patch("/api/merchant/orders/"+cancelledId+"/status"),merchantA,Map.of("status",handoff,"version",cancel.path("order").path("version").asLong())).andExpect(status().isOk()).andReturn());
            cancel=body(send(patch("/api/merchant/orders/"+cancelledId+"/status"),merchantA,Map.of("status","CANCELLED","version",cancel.path("order").path("version").asLong())).andExpect(status().isOk()).andReturn());
            send(patch("/api/merchant/orders/"+cancelledId+"/status"),merchantA,Map.of("status","CANCELLED","version",cancel.path("order").path("version").asLong())).andExpect(status().isOk());
            assertEquals(0,stocks.findByProductIdAndMerchantId(productId,merchantAId).orElseThrow().getQuantity().compareTo(new BigDecimal("8")));
        }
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
    JsonNode merchantSettings(Cookie owner,Map<String,Object> extra) throws Exception {
        JsonNode profile=body(send(get("/api/merchant/me"),owner,null).andExpect(status().isOk()).andReturn());
        var payload=new HashMap<String,Object>();
        for(String key:List.of("businessName","phone","description","governorate","city","street"))
            if(profile.path("merchant").hasNonNull(key))payload.put(key,profile.path("merchant").path(key).asText());
        for(String key:List.of("bankAccount","bankName","accountHolder","iban","instapayAddress","vodafoneCash","walletName","walletNumber"))
            if(profile.hasNonNull(key))payload.put(key,profile.path(key).asText());
        payload.put("offersDelivery",profile.path("merchant").path("offersDelivery").asBoolean());payload.putAll(extra);
        return body(send(put("/api/merchant/me"),owner,payload).andExpect(status().isOk()).andReturn());
    }
    @Test void stockAlertsAreStrictPaginatedPrivateAndClearAfterRestocking() throws Exception {
        var created=body(send(post("/api/merchant/products"),merchantA,Map.of("name","Alert "+UUID.randomUUID(),"unitName","kg","price","5","initialQuantity","4","lowStockThreshold","5")).andExpect(status().isCreated()).andReturn());
        long id=created.path("id").asLong();
        send(post("/api/merchant/products"),merchantA,Map.of("name","Equal "+UUID.randomUUID(),"unitName","kg","price","5","initialQuantity","5","lowStockThreshold","5")).andExpect(status().isCreated());
        send(post("/api/merchant/products"),merchantB,Map.of("name","Foreign alert "+UUID.randomUUID(),"unitName","kg","price","5","initialQuantity","1","lowStockThreshold","5")).andExpect(status().isCreated());
        send(get("/api/merchant/products/low-stock?size=1"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(id));
        send(get("/api/merchant/products/low-stock"),customer,null).andExpect(status().isForbidden());
        send(get("/api/merchants/"+merchantAId+"/products?query="+created.path("name").asText()),customer,null).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].lowStockThreshold").doesNotExist());
        send(put("/api/merchant/products/"+id+"/stock"),merchantA,Map.of("quantity","10","version",created.path("stockVersion").asLong())).andExpect(status().isOk());
        send(get("/api/merchant/products/low-stock"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        send(post("/api/merchant/products"),merchantA,Map.of("name","Bad alert","unitName","kg","price","5","lowStockThreshold","-1")).andExpect(status().isBadRequest());
    }
    @Test void paymentAccountsStayPrivateAndSurviveProfileReload() throws Exception {
        var updated=merchantSettings(merchantA,Map.of("bankName","Audit bank","accountHolder","Test owner","bankAccount","TEST-ACCOUNT-ONLY","iban","EG"+"0".repeat(27),"instapayAddress","audit@instapay","vodafoneCash","01010000999","walletName","Audit wallet","walletNumber","01110000999"));
        assertEquals("Audit bank",updated.path("bankName").asText());
        send(get("/api/merchant/me"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.instapayAddress").value("audit@instapay"));
        send(get("/api/merchants/"+merchantAId),customer,null).andExpect(status().isOk()).andExpect(jsonPath("$.bankAccount").doesNotExist()).andExpect(jsonPath("$.iban").doesNotExist());
        send(get("/api/merchant/me"),merchantB,null).andExpect(status().isOk()).andExpect(jsonPath("$.instapayAddress").doesNotExist());
    }
    @Test void deliveryRequestsHaveScopedAccessAndCompleteTheOrderOnce() throws Exception {
        merchantSettings(merchantB,Map.of("offersDelivery",true));
        try {
            send(get("/api/merchant/delivery-offices?query=Company B&size=1"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(merchantBId));
            long productId=product(merchantA,"Courier","10").path("id").asLong();
            var detail=order(productId,"SHIPPING","Original test address");long orderId=detail.path("order").path("id").asLong();
            var payload=Map.of("deliveryMerchantId",merchantBId,"destination","Audit delivery destination","notes","Synthetic parcel");
            send(post("/api/merchant/orders/"+orderId+"/delivery-requests"),merchantC,payload).andExpect(status().isNotFound());
            send(post("/api/merchant/orders/"+orderId+"/delivery-requests"),customer,payload).andExpect(status().isForbidden());
            send(post("/api/merchant/orders/"+orderId+"/delivery-requests"),merchantA,Map.of("deliveryMerchantId",merchantAId,"destination","Address")).andExpect(status().isBadRequest());
            var request=body(send(post("/api/merchant/orders/"+orderId+"/delivery-requests"),merchantA,payload).andExpect(status().isCreated()).andReturn());long requestId=request.path("id").asLong();
            var officeProfile=body(send(get("/api/merchant/me"),merchantB,null).andExpect(status().isOk()).andReturn());
            send(get("/api/merchant/delivery-offices").param("query",officeProfile.path("merchant").path("merchantCode").asText()),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
            String orderNumber=body(send(get("/api/orders/"+orderId),merchantA,null).andExpect(status().isOk()).andReturn()).path("order").path("orderNumber").asText();
            send(get("/api/merchant/orders/inbox").param("query",orderNumber).param("size","1"),merchantB,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].delivery.id").value(requestId)).andExpect(jsonPath("$.content[0].order").isEmpty());
            send(get("/api/merchant/orders/inbox").param("query",orderNumber),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].order.id").value(orderId)).andExpect(jsonPath("$.content[0].delivery").isEmpty());
            send(get("/api/merchant/orders/inbox").param("query",orderNumber),merchantC,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
            send(get("/api/merchant/orders/inbox"),customer,null).andExpect(status().isForbidden());
            send(post("/api/merchant/orders/"+orderId+"/delivery-requests"),merchantA,payload).andExpect(status().isConflict());
            send(get("/api/merchant/delivery-requests"),merchantC,null).andExpect(status().isOk()).andExpect(jsonPath("$.content[?(@.orderId == "+orderId+")]").isEmpty());
            send(get("/api/orders/"+orderId),merchantB,null).andExpect(status().isNotFound());
            send(get("/api/merchant/orders/"+orderId+"/delivery-requests"),merchantB,null).andExpect(status().isNotFound());
            send(patch("/api/merchant/delivery-requests/"+requestId+"/status"),merchantC,Map.of("status","ACCEPTED","version",0)).andExpect(status().isNotFound());
            send(patch("/api/merchant/delivery-requests/"+requestId+"/status"),merchantA,Map.of("status","ACCEPTED","version",0)).andExpect(status().isBadRequest());
            send(patch("/api/merchant/delivery-requests/"+requestId+"/status"),merchantB,Map.of("status","ACCEPTED","version",99)).andExpect(status().isConflict());
            request=body(send(patch("/api/merchant/delivery-requests/"+requestId+"/status"),merchantB,Map.of("status","ACCEPTED","version",request.path("version").asLong())).andExpect(status().isOk()).andReturn());
            var completed=body(send(patch("/api/merchant/delivery-requests/"+requestId+"/status"),merchantB,Map.of("status","COMPLETED","version",request.path("version").asLong())).andExpect(status().isOk()).andReturn());
            send(get("/api/merchant/orders/inbox").param("query",orderNumber),merchantB,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
            assertEquals("COMPLETED",completed.path("status").asText());
            send(get("/api/orders/"+orderId),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.order.status").value("DELIVERED"));
            send(patch("/api/merchant/delivery-requests/"+requestId+"/status"),merchantB,Map.of("status","COMPLETED","version",completed.path("version").asLong())).andExpect(status().isBadRequest());
            assertEquals(0,stocks.findByProductIdAndMerchantId(productId,merchantAId).orElseThrow().getQuantity().compareTo(new BigDecimal("8")));
            // The office remains a normal merchant and can sell its own products.
            long officeProduct=product(merchantB,"Office product","5").path("id").asLong();
            send(post("/api/customer/orders"),customer,Map.of("merchantId",merchantBId,"fulfillmentType","PICKUP","items",List.of(Map.of("productId",officeProduct,"quantity",1)))).andExpect(status().isCreated());
        } finally { merchantSettings(merchantB,Map.of("offersDelivery",false)); }
    }
    @Test void cancellationHidesOrdersAndInvalidatesDeliveryRequests() throws Exception {
        merchantSettings(merchantB,Map.of("offersDelivery",true));
        try {
            long productId=product(merchantA,"Cancel courier","10").path("id").asLong();var detail=order(productId,"PICKUP",null);
            long id=detail.path("order").path("id").asLong();String number=detail.path("order").path("orderNumber").asText();
            var request=body(send(post("/api/merchant/orders/"+id+"/delivery-requests"),merchantA,Map.of("deliveryMerchantId",merchantBId,"destination","Test destination")).andExpect(status().isCreated()).andReturn());
            send(post("/api/customer/orders/"+id+"/cancel"),customer,Map.of("version",detail.path("order").path("version").asLong())).andExpect(status().isOk());
            send(get("/api/merchant/orders?view=ALL&query="+number),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
            send(get("/api/merchant/orders/"+id+"/delivery-requests"),merchantA,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
            send(patch("/api/merchant/delivery-requests/"+request.path("id").asLong()+"/status"),merchantB,Map.of("status","ACCEPTED","version",request.path("version").asLong())).andExpect(status().isConflict());
            var visible=body(send(get("/api/customer/orders?size=100"),customer,null).andExpect(status().isOk()).andReturn());
            for(var item:visible.path("content"))assertNotEquals(id,item.path("id").asLong());
            send(get("/api/orders/"+id),customer,null).andExpect(status().isOk()).andExpect(jsonPath("$.order.status").value("CANCELLED"));
        } finally { merchantSettings(merchantB,Map.of("offersDelivery",false)); }
    }
    @Test void courierCustomersAndDefaultAddressesRemainScopedWithoutChangingAccountTypes() throws Exception {
        merchantSettings(merchantB,Map.of("offersDelivery",false));
        long officeProduct=product(merchantB,"Office stages","20").path("id").asLong();
        var ownPayload=Map.of("merchantId",merchantBId,"fulfillmentType","PICKUP","items",List.of(Map.of("productId",officeProduct,"quantity",1)));
        var legacy=body(send(post("/api/customer/orders"),otherCustomer,ownPayload).andExpect(status().isCreated()).andReturn());
        long legacyId=legacy.path("order").path("id").asLong();
        legacy=body(send(patch("/api/merchant/orders/"+legacyId+"/status"),merchantB,Map.of("status","READY_FOR_PICKUP","version",legacy.path("order").path("version").asLong())).andExpect(status().isOk()).andReturn());
        merchantSettings(merchantB,Map.of("offersDelivery",true));
        try {
            send(get("/api/merchant/orders/inbox").param("query",legacy.path("order").path("orderNumber").asText()),merchantB,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
            send(patch("/api/merchant/orders/"+legacyId+"/status"),merchantB,Map.of("status","COMPLETED","version",legacy.path("order").path("version").asLong())).andExpect(status().isOk());
            var officeOrder=body(send(post("/api/customer/orders"),otherCustomer,ownPayload).andExpect(status().isCreated()).andReturn());long officeOrderId=officeOrder.path("order").path("id").asLong();long officeVersion=officeOrder.path("order").path("version").asLong();
            send(patch("/api/merchant/orders/"+officeOrderId+"/status"),merchantB,Map.of("status","READY_FOR_PICKUP","version",officeVersion)).andExpect(status().isBadRequest());
            send(patch("/api/merchant/orders/"+officeOrderId+"/status"),merchantB,Map.of("status","COMPLETED","version",officeVersion)).andExpect(status().isOk());
            long senderId=body(send(get("/api/merchant/me"),merchantC,null).andExpect(status().isOk()).andReturn()).path("merchant").path("id").asLong();
            long parcelProduct=product(merchantC,"Business customer parcels","10").path("id").asLong();
            for(int i=0;i<2;i++){
                var parcel=body(send(post("/api/customer/orders"),otherCustomer,Map.of("merchantId",senderId,"fulfillmentType","PICKUP","items",List.of(Map.of("productId",parcelProduct,"quantity",1)))).andExpect(status().isCreated()).andReturn());long parcelId=parcel.path("order").path("id").asLong();
                assertTrue(parcel.path("shippingAddress").isNull());assertTrue(parcel.path("deliveryAddress").asText().contains("Street 1 building 2"));
                send(post("/api/merchant/orders/"+parcelId+"/delivery-requests"),merchantC,Map.of("deliveryMerchantId",merchantBId,"destination",parcel.path("deliveryAddress").asText())).andExpect(status().isCreated());
                send(get("/api/orders/"+parcelId),merchantB,null).andExpect(status().isNotFound());
            }
            send(get("/api/merchant/customers?query=Company C&size=1"),merchantB,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(senderId)).andExpect(jsonPath("$.content[0].type").value("MERCHANT"));
            var business=body(send(get("/api/merchant/customers/business/"+senderId),merchantB,null).andExpect(status().isOk()).andReturn());assertEquals(2,business.path("requestCount").asInt());assertTrue(business.path("address").asText().contains("Street 1 building 2"));assertFalse(business.toString().contains("bankAccount"));assertFalse(business.toString().contains("password"));
            send(get("/api/merchant/customers/business/"+senderId+"/requests?size=1"),merchantB,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.content.length()").value(1));
            send(get("/api/merchant/customers/business/"+senderId),merchantA,null).andExpect(status().isNotFound());send(get("/api/merchant/customers/business/"+senderId),customer,null).andExpect(status().isForbidden());
            var directory=body(send(get("/api/merchant/customers?size=1"),merchantB,null).andExpect(status().isOk()).andReturn());var dashboard=body(send(get("/api/merchant/dashboard"),merchantB,null).andExpect(status().isOk()).andReturn());assertEquals(directory.path("totalElements").asLong(),dashboard.path("customerCount").asLong());
            send(get("/api/auth/me"),merchantC,null).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("MERCHANT"));
        } finally {merchantSettings(merchantB,Map.of("offersDelivery",false));}
    }
    @Test void complaintsCanMoveIntoProgressWithoutLosingTenantProtection() throws Exception {
        long productId=product(merchantA,"Complaint flow","5").path("id").asLong();order(productId,"PICKUP",null);
        var complaint=body(send(post("/api/complaints"),customer,Map.of("merchantId",merchantAId,"subject","Progress test","message","Synthetic message")).andExpect(status().isCreated()).andReturn());
        send(patch("/api/complaints/"+complaint.path("id").asLong()+"/status"),merchantB,Map.of("status","IN_PROGRESS","version",0)).andExpect(status().isNotFound());
        send(patch("/api/complaints/"+complaint.path("id").asLong()+"/status"),merchantA,Map.of("status","IN_PROGRESS","version",0)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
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
