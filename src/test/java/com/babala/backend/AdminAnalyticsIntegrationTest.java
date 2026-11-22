package com.babala.backend;
import tools.jackson.databind.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.http.MediaType;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:adminanalytics;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop","BABALA_INITIAL_ADMIN_EMAIL=analytics-admin@example.test"})
@AutoConfigureMockMvc @TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AdminAnalyticsIntegrationTest {
 @Autowired MockMvc mvc;@Autowired ObjectMapper json;
 Cookie admin,first,second,courier,customer,other;long firstId,secondId,courierId,customerId,otherId,orderId,productId;
 @org.springframework.test.context.DynamicPropertySource static void secrets(org.springframework.test.context.DynamicPropertyRegistry registry){registry.add("app.security.jwt-secret",TestSecrets::jwtSecret);registry.add("BABALA_INITIAL_ADMIN_PASSWORD",TestSecrets::password);}
 ResultActions send(MockHttpServletRequestBuilder request,Cookie actor,Object body) throws Exception {request.with(csrf());if(actor!=null)request.cookie(actor);if(body!=null)request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));return mvc.perform(request);}
 JsonNode body(ResultActions result) throws Exception{return json.readTree(result.andReturn().getResponse().getContentAsString());}
 Cookie login(String email) throws Exception{return send(post("/api/auth/login"),null,Map.of("identifier",email,"password",TestSecrets.password())).andExpect(status().isOk()).andReturn().getResponse().getCookie("BABALA_TOKEN");}
 Map<String,Object> account(String email,String phone){return Map.of("email",email,"phone",phone,"fullName","Analytics Owner","password",TestSecrets.password(),"address",Map.of("addressName","Home","governorate","Cairo","city","Cairo","street","Analytics street"));}
 long merchant(String email,String phone,String name) throws Exception{return body(send(post("/api/auth/register/merchant"),null,Map.of("account",account(email,phone),"businessName",name)).andExpect(status().isCreated())).path("merchantId").asLong();}
 long customer(String email,String phone) throws Exception{return body(send(post("/api/auth/register/customer"),null,account(email,phone)).andExpect(status().isCreated())).path("customerId").asLong();}
 long product(Cookie owner,String name,int price) throws Exception{return body(send(post("/api/merchant/products"),owner,Map.of("name",name,"unitName","piece","price",price,"initialQuantity",20)).andExpect(status().isCreated())).path("id").asLong();}
 JsonNode order(Cookie buyer,long merchant,long product) throws Exception{return body(send(post("/api/customer/orders"),buyer,Map.of("merchantId",merchant,"fulfillmentType","PICKUP","items",List.of(Map.of("productId",product,"quantity",1)))).andExpect(status().isCreated()));}
 @BeforeAll void fixtures() throws Exception {
  firstId=merchant("analytics-first@example.test","01088880001","Analytics First");secondId=merchant("analytics-second@example.test","01088880002","Analytics Second");courierId=merchant("analytics-courier@example.test","01088880003","Analytics Courier");customerId=customer("analytics-customer@example.test","01088880004");otherId=customer("analytics-other@example.test","01088880005");
  admin=login("analytics-admin@example.test");first=login("analytics-first@example.test");second=login("analytics-second@example.test");courier=login("analytics-courier@example.test");customer=login("analytics-customer@example.test");other=login("analytics-other@example.test");
  send(put("/api/merchant/me"),courier,Map.of("businessName","Analytics Courier","phone","01088880003","governorate","Cairo","city","Cairo","street","Analytics street","offersDelivery",true)).andExpect(status().isOk());
  productId=product(first,"Analytics product A",10);long b=product(second,"Analytics product B",25),c=product(courier,"Analytics product C",5);
  orderId=order(customer,firstId,productId).path("order").path("id").asLong();order(customer,firstId,productId);order(customer,secondId,b);order(customer,courierId,c);
  var cancelled=order(other,firstId,productId);send(post("/api/customer/orders/"+cancelled.path("order").path("id").asLong()+"/cancel"),other,Map.of("version",cancelled.path("order").path("version").asLong())).andExpect(status().isOk());
  send(post("/api/merchant/orders/"+orderId+"/delivery-requests"),first,Map.of("deliveryMerchantId",courierId,"destination","Analytics destination")).andExpect(status().isCreated());
  send(post("/api/complaints"),customer,Map.of("merchantId",firstId,"subject","Analytics complaint","message","Test details")).andExpect(status().isCreated());
 }
 @Test void adminReadsCompleteScopedPaginatedStatisticsWithoutExposingCredentials() throws Exception {
  var overview=body(send(get("/api/admin/dashboard"),admin,null).andExpect(status().isOk()));assertEquals(6,overview.path("userCount").asInt());assertEquals(2,overview.path("customerCount").asInt());assertEquals(3,overview.path("merchantCount").asInt());assertEquals(1,overview.path("deliveryOfficeCount").asInt());assertEquals(5,overview.path("orderCount").asInt());assertEquals(50,overview.path("sales").asInt());assertEquals(1,overview.path("ordersByStatus").path("CANCELLED").asInt());
  for(String path:List.of("/api/admin/dashboard","/api/admin/accounts","/api/admin/customers/"+customerId,"/api/admin/merchants/"+firstId,"/api/admin/orders/"+orderId,"/api/admin/complaints")){
   send(get(path),null,null).andExpect(status().isUnauthorized());for(Cookie blocked:List.of(first,courier,customer))send(get(path),blocked,null).andExpect(status().isForbidden());
  }
  send(get("/api/admin/accounts?type=DELIVERY&size=1"),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].type").value("DELIVERY"));
  send(get("/api/admin/accounts?type=INVALID"),admin,null).andExpect(status().isBadRequest());
  var accounts=body(send(get("/api/admin/accounts?size=1"),admin,null).andExpect(status().isOk()));assertEquals(6,accounts.path("totalElements").asInt());assertEquals(1,accounts.path("content").size());assertFalse(accounts.toString().contains("password"));
  send(get("/api/admin/customers?query=analytics-customer&size=1"),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(customerId));
  send(get("/api/admin/customers/"+customerId),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.statistics.orderCount").value(4)).andExpect(jsonPath("$.statistics.totalAmount").value(50)).andExpect(jsonPath("$.statistics.minAmount").value(5)).andExpect(jsonPath("$.statistics.maxAmount").value(25)).andExpect(jsonPath("$.statistics.partnerCount").value(3));
  send(get("/api/admin/customers/"+otherId),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.statistics.cancelledOrderCount").value(1)).andExpect(jsonPath("$.statistics.totalAmount").value(0)).andExpect(jsonPath("$.statistics.minAmount").isEmpty());
  var partners=body(send(get("/api/admin/customers/"+customerId+"/merchants?size=1"),admin,null).andExpect(status().isOk()));assertEquals(3,partners.path("totalElements").asInt());assertEquals(firstId,partners.path("content").path(0).path("id").asLong());assertEquals(2,partners.path("content").path(0).path("statistics").path("orderCount").asInt());
  send(get("/api/admin/merchants/"+firstId),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.ownerName").value("Analytics Owner")).andExpect(jsonPath("$.statistics.orderCount").value(3)).andExpect(jsonPath("$.statistics.totalAmount").value(20)).andExpect(jsonPath("$.statistics.partnerCount").value(2));
  send(get("/api/admin/merchants/"+firstId+"/customers?size=1"),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
  send(get("/api/admin/merchants/"+firstId+"/products"),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].quantity").value(18));
  send(get("/api/admin/customers/"+customerId+"/addresses"),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].street").value("Analytics street"));
  send(get("/api/admin/orders?customerId="+customerId+"&size=2"),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(4));
  send(get("/api/admin/orders?merchantId="+firstId+"&status=CANCELLED"),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
  send(get("/api/admin/orders/"+orderId),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].unitPrice").value(10));
  send(get("/api/orders/"+orderId),second,null).andExpect(status().isNotFound());
  send(get("/api/admin/complaints?customerId="+customerId),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
  for(String path:List.of("/api/admin/merchants/"+courierId+"/delivery-partners?direction=incoming","/api/admin/merchants/"+firstId+"/delivery-partners?direction=outgoing","/api/admin/customers/"+customerId+"/delivery-partners"))send(get(path),admin,null).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].statistics.totalAmount").value(10));
  send(get("/api/merchant/dashboard"),courier,null).andExpect(status().isOk()).andExpect(jsonPath("$.orderCount").value(1)).andExpect(jsonPath("$.deliveryOrderCount").value(1)).andExpect(jsonPath("$.totalOrderCount").value(2));
  send(get("/api/admin/customers/99999999"),admin,null).andExpect(status().isNotFound());send(get("/api/admin/orders?size=101"),admin,null).andExpect(status().isBadRequest());
 }
}
