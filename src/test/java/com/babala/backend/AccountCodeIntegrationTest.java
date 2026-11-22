package com.babala.backend;
import com.babala.backend.repository.*;
import com.babala.backend.service.AccountMailService;
import tools.jackson.databind.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import org.springframework.http.MediaType;
import java.util.*;
import java.util.concurrent.*;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:recoverycodes;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop","BABALA_INITIAL_ADMIN_EMAIL=code-admin@example.test"})
@AutoConfigureMockMvc @TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AccountCodeIntegrationTest {
 @Autowired MockMvc mvc;@Autowired ObjectMapper json;@Autowired UserRepository users;@Autowired AccountActionTokenRepository tokens;
 @MockitoBean AccountMailService mail;
 record Sent(String email,String code){}
 final BlockingQueue<Sent> mailbox=new LinkedBlockingQueue<>();String remote="127.0.0.60";
 @org.springframework.test.context.DynamicPropertySource static void secrets(org.springframework.test.context.DynamicPropertyRegistry registry){registry.add("app.security.jwt-secret",TestSecrets::jwtSecret);registry.add("BABALA_INITIAL_ADMIN_PASSWORD",TestSecrets::password);}
 @BeforeEach void capture(){when(mail.available()).thenReturn(true);doAnswer(inv->{String body=inv.getArgument(2);assertTrue(body.chars().allMatch(c->c<128));assertFalse(body.contains("http"));var match=java.util.regex.Pattern.compile("\\b[0-9]{8}\\b").matcher(body);assertTrue(match.find());mailbox.add(new Sent(inv.getArgument(0),match.group()));return null;}).when(mail).sendCode(anyString(),anyString(),anyString());}
 MvcResult post(String path,Cookie cookie,Object body,int expected)throws Exception{var request=org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path).with(csrf()).with(req->{req.setRemoteAddr(remote);return req;}).contentType(MediaType.APPLICATION_JSON);if(cookie!=null)request.cookie(cookie);if(body!=null)request.content(json.writeValueAsString(body));return mvc.perform(request).andExpect(status().is(expected)).andReturn();}
 Cookie login(String email,String password)throws Exception{return post("/api/auth/login",null,Map.of("identifier",email,"password",password),200).getResponse().getCookie("BABALA_TOKEN");}
 void register(String role,String email,String phone)throws Exception{var account=Map.of("email",email,"phone",phone,"fullName","Recovery code test","password",TestSecrets.password(),"address",Map.of("addressName","Home","governorate","Cairo","city","Cairo","street","Test street"));post("/api/auth/register/"+role,null,role.equals("merchant")?Map.of("account",account,"businessName","Code store"):account,201);}
 String code(String email)throws Exception{post("/api/auth/forgot-password-code",null,Map.of("email",email),202);var sent=mailbox.poll(10,TimeUnit.SECONDS);assertNotNull(sent);assertEquals(email,sent.email());
  // The SMTP mock observes delivery before the asynchronous transaction commits.
  long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
  while(tokens.findAll().stream().noneMatch(token->token.getEmail().equals(email)&&token.getPurpose().equals("RESET_PASSWORD"))){
   if(System.nanoTime()>deadline)fail("Recovery token transaction did not commit");Thread.sleep(10);
  }
  return sent.code();}
 @Test void codesRecoverEveryRoleVerifyOwnershipAndRevokeAllSessions()throws Exception{
  int number=0;for(String role:List.of("customer","merchant","admin")){remote="127.0.0."+(60+(++number));String email=role.equals("admin")?"code-admin@example.test":"code-"+role+"@example.test";if(!role.equals("admin"))register(role,email,"0104444000"+number);
   Cookie first=login(email,TestSecrets.password()),second=login(email,TestSecrets.password());String code=code(email);assertTrue(code.matches("[0-9]{8}"));assertFalse(tokens.findAll().stream().anyMatch(token->token.getTokenHash().equals(code)));
   var change=new HashMap<String,Object>(Map.of("email",email,"code",code,"password","123456789"));post("/api/auth/reset-password-code",null,change,400);
   change.put("password","A1"+UUID.randomUUID());String next=(String)change.get("password");change.put("code",code.equals("00000000")?"00000001":"00000000");post("/api/auth/reset-password-code",null,change,400);change.put("code",code);
   mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/reset-password-code").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(change))).andExpect(status().isForbidden());
   if(role.equals("admin")){var pool=Executors.newFixedThreadPool(2);try{var start=new CountDownLatch(1);var jobs=new ArrayList<Future<Integer>>();for(int i=0;i<2;i++)jobs.add(pool.submit(()->{start.await();return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/reset-password-code").with(csrf()).with(req->{req.setRemoteAddr(remote);return req;}).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(change))).andReturn().getResponse().getStatus();}));start.countDown();var statuses=new ArrayList<Integer>();for(var job:jobs)statuses.add(job.get(15,TimeUnit.SECONDS));Collections.sort(statuses);assertEquals(List.of(204,400),statuses);}finally{pool.shutdownNow();}}
   else post("/api/auth/reset-password-code",null,change,204);
   for(Cookie revoked:List.of(first,second))mvc.perform(get("/api/auth/me").cookie(revoked)).andExpect(status().isUnauthorized());post("/api/auth/reset-password-code",null,change,400);post("/api/auth/login",null,Map.of("identifier",email,"password",TestSecrets.password()),401);
   Cookie updated=login(email,next);mvc.perform(get("/api/auth/me").cookie(updated)).andExpect(status().isOk()).andExpect(jsonPath("$.emailVerified").value(true));
  }
 }
 @Test void expiredCodesAndFiveWrongAttemptsCannotResetPassword()throws Exception{
  remote="127.0.0.70";String email="code-attempts@example.test";register("customer",email,"01044440004");String code=code(email);var row=tokens.findAll().stream().filter(token->token.getEmail().equals(email)&&token.getPurpose().equals("RESET_PASSWORD")).findFirst().orElseThrow();row.setExpiresAt(Instant.now().minusSeconds(1));tokens.save(row);var change=new HashMap<String,Object>(Map.of("email",email,"code",code,"password","Abcdef12"));post("/api/auth/reset-password-code",null,change,400);row.setExpiresAt(Instant.now().plusSeconds(900));tokens.save(row);
  change.put("code",code.equals("00000000")?"00000001":"00000000");for(int i=0;i<5;i++)post("/api/auth/reset-password-code",null,change,400);assertEquals(5,tokens.findById(row.getId()).orElseThrow().getFailedAttempts());change.put("code",code);post("/api/auth/reset-password-code",null,change,400);login(email,TestSecrets.password());
  post("/api/auth/forgot-password-code",null,Map.of("email",email),202);post("/api/auth/forgot-password-code",null,Map.of("email","unknown-code@example.test"),202);assertNull(mailbox.poll(500,TimeUnit.MILLISECONDS));
 }
}
