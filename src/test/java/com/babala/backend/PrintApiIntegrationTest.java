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

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "spring.datasource.url=jdbc:h2:mem:printing;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PrintApiIntegrationTest {
    @org.springframework.boot.test.web.server.LocalServerPort int port;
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
    void enabled(boolean flag) throws Exception {
        send(put("/api/merchant/settings"),merchantA,Map.of("acceptsOrders",true,"allowsShipping",true,"allowsPickup",true,"showProductPrices",true,"showProductQuantities",true,"autoPrintOrders",flag)).andExpect(status().isOk());
    }
    JsonNode pair(Cookie merchant) throws Exception {return body(send(post("/api/merchant/print-device"),merchant,Map.of("name","Test Windows device")).andExpect(status().isOk()).andReturn());}
    ResultActions device(MockHttpServletRequestBuilder request,JsonNode tokens,Object payload) throws Exception {
        request.header("Authorization","Bearer "+tokens.path("accessToken").asText()).contentType(MediaType.APPLICATION_JSON);
        if(payload!=null)request.content(json.writeValueAsString(payload));return mvc.perform(request);
    }
    @Test void secureDurablePrintingLifecycle() throws Exception {
        enabled(true);
        send(put("/api/merchant/settings"),merchantB,Map.of("acceptsOrders",true,"allowsShipping",true,"allowsPickup",true,"showProductPrices",true,"showProductQuantities",true,"autoPrintOrders",true)).andExpect(status().isOk());
        var a=pair(merchantA);var b=pair(merchantB);
        send(post("/api/merchant/print-device"),customer,Map.of("name","forbidden")).andExpect(status().isForbidden());
        send(get("/api/print-agent/sync"),merchantA,null).andExpect(status().isUnauthorized());
        device(get("/api/merchant/orders"),a,null).andExpect(status().isUnauthorized());
        var p=product(merchantA,"Print", "40");var order=order(p.path("id").asLong(),"PICKUP",null);
        var sync=body(device(get("/api/print-agent/sync"),a,null).andExpect(status().isOk()).andReturn());
        assertTrue(sync.path("enabled").asBoolean());assertEquals(1,sync.path("jobs").size());
        String id=sync.path("jobs").get(0).path("id").asText();String url="/api/print-agent/jobs/"+id;
        device(get(url),b,null).andExpect(status().isNotFound());device(post(url+"/claim"),b,null).andExpect(status().isNotFound());
        var claim=body(device(post(url+"/claim"),a,null).andExpect(status().isOk()).andReturn());
        assertEquals(order.path("order").path("orderNumber").asText(),claim.path("receipt").path("orderNumber").asText());
        assertEquals(1,claim.path("receipt").path("items").size());
        String lease=claim.path("job").path("lease").asText();
        device(post(url+"/begin"),a,Map.of("lease",UUID.randomUUID().toString())).andExpect(status().isConflict());
        enabled(false);device(post(url+"/begin"),a,Map.of("lease",lease)).andExpect(status().isConflict());enabled(true);
        device(post(url+"/begin"),a,Map.of("lease",lease)).andExpect(status().isOk());
        device(post(url+"/begin"),a,Map.of("lease",lease)).andExpect(status().isConflict());
        device(post(url+"/result"),a,Map.of("lease",lease,"status","FAILED")).andExpect(status().isConflict());
        device(post(url+"/result"),a,Map.of("lease",lease,"status","SPOOLED")).andExpect(status().isOk());
        device(post(url+"/result"),a,Map.of("lease",lease,"status","SPOOLED")).andExpect(status().isOk());
        device(post(url+"/claim"),a,null).andExpect(status().isConflict());
        String nonce=UUID.randomUUID().toString();var refresh=Map.of("refreshToken",a.path("refreshToken").asText(),"requestId",nonce);
        var rotated=body(mvc.perform(post("/api/print-agent/refresh").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(refresh))).andExpect(status().isOk()).andReturn());
        var retry=body(mvc.perform(post("/api/print-agent/refresh").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(refresh))).andExpect(status().isOk()).andReturn());
        assertEquals(rotated.path("accessToken"),retry.path("accessToken"));
        device(get("/api/print-agent/sync"),a,null).andExpect(status().isUnauthorized());
        device(get("/api/print-agent/sync"),rotated,null).andExpect(status().isOk());
        var received=new java.util.concurrent.LinkedBlockingQueue<String>();
        var socket=java.net.http.HttpClient.newHttpClient().newWebSocketBuilder().header("Authorization","Bearer "+rotated.path("accessToken").asText())
            .buildAsync(java.net.URI.create("ws://127.0.0.1:"+port+"/api/print-agent/ws"),new java.net.http.WebSocket.Listener(){
                public void onOpen(java.net.http.WebSocket s){s.request(1);}
                public java.util.concurrent.CompletionStage<?> onText(java.net.http.WebSocket s,CharSequence data,boolean last){received.add(data.toString());s.request(1);return null;}
            }).get(10,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals("{\"type\":\"sync\"}",received.poll(10,java.util.concurrent.TimeUnit.SECONDS));
        enabled(false);
        assertEquals("{\"type\":\"sync\"}",received.poll(10,java.util.concurrent.TimeUnit.SECONDS));
        socket.sendClose(java.net.http.WebSocket.NORMAL_CLOSURE,"done").get(5,java.util.concurrent.TimeUnit.SECONDS);
        send(delete("/api/merchant/print-device"),merchantA,null).andExpect(status().isOk());
        device(get("/api/print-agent/sync"),rotated,null).andExpect(status().isUnauthorized());
    }
}
