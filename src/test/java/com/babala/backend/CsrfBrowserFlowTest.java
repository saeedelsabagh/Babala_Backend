package com.babala.backend;
import tools.jackson.databind.*;
import com.babala.backend.security.SessionCookie;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:csrf;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class CsrfBrowserFlowTest {
 @Autowired MockMvc mvc;
 @Autowired ObjectMapper json;
 @Test void readinessIsPublicWithoutCreatingACookie() throws Exception {
  mvc.perform(get("/api/health")).andExpect(status().isOk())
      .andExpect(jsonPath("$.status").value("UP"))
      .andExpect(header().doesNotExist("Set-Cookie"));
 }
 @Test void untrustedOriginsAreRejected() throws Exception {
  mvc.perform(get("/api/auth/csrf").header("Origin","https://untrusted.example.test"))
      .andExpect(status().isForbidden());
 }
 @org.springframework.test.context.DynamicPropertySource
 static void testJwt(org.springframework.test.context.DynamicPropertyRegistry registry) { registry.add("app.security.jwt-secret",TestSecrets::jwtSecret); }
 @Test void actualCookieAndHeaderAllowRegistrationAndLogin() throws Exception {
  // No csrf() test helper: exercise the production token repository and cookie.
  var result=mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
  var token=json.readTree(result.getResponse().getContentAsString());
  String cookie=result.getResponse().getHeader("Set-Cookie");assertNotNull(cookie);
  String value=cookie.split(";",2)[0].substring("XSRF-TOKEN=".length());
  var csrfCookie=new Cookie("XSRF-TOKEN",value);
  var account=Map.of("email","csrf@example.test","phone","01010000111","fullName","CSRF Test","password",TestSecrets.password(),"address",Map.of("addressName","Home","governorate","Cairo","city","Nasr","street","Street 1"));
  mvc.perform(post("/api/auth/register/customer").cookie(csrfCookie).header(token.path("headerName").asText(),token.path("token").asText()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(account))).andExpect(status().isCreated());
  var login=mvc.perform(post("/api/auth/login").cookie(csrfCookie).header(token.path("headerName").asText(),token.path("token").asText()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("identifier","csrf@example.test","password",TestSecrets.password())))).andExpect(status().isOk()).andReturn();
  String jwt=login.getResponse().getHeader("Set-Cookie");assertNotNull(jwt);
  var authCookie=new Cookie(SessionCookie.NAME,jwt.split(";",2)[0].substring((SessionCookie.NAME+"=").length()));
  mvc.perform(get("/api/auth/me").cookie(authCookie)).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("CUSTOMER"));
  mvc.perform(post("/api/auth/logout").cookie(authCookie)).andExpect(status().isForbidden());
  mvc.perform(get("/api/auth/login")).andExpect(status().isMethodNotAllowed());
  mvc.perform(post("/api/auth/login").cookie(csrfCookie).header(token.path("headerName").asText(),token.path("token").asText()).contentType(MediaType.TEXT_PLAIN).content("invalid"))
      .andExpect(status().isUnsupportedMediaType());
  mvc.perform(post("/api/auth/login").cookie(csrfCookie).header(token.path("headerName").asText(),token.path("token").asText())
      .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("identifier","csrf@example.test","password","ا".repeat(100)))))
      .andExpect(status().isUnauthorized());
 }
}
