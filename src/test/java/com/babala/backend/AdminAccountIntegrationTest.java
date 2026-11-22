package com.babala.backend;
import com.babala.backend.repository.UserRepository;
import tools.jackson.databind.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.*;
import org.springframework.http.MediaType;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:adminaccount;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop","BABALA_INITIAL_ADMIN_EMAIL=admin-account@example.test","BABALA_INITIAL_ADMIN_NAME=Platform Owner"})
@AutoConfigureMockMvc
class AdminAccountIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @org.springframework.test.context.DynamicPropertySource
    static void secrets(org.springframework.test.context.DynamicPropertyRegistry registry) {
        registry.add("app.security.jwt-secret",TestSecrets::jwtSecret);
        registry.add("BABALA_INITIAL_ADMIN_PASSWORD",TestSecrets::password);
    }
    Cookie login(String identifier,String password) throws Exception {
        return mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("identifier",identifier,"password",password))))
            .andExpect(status().isOk()).andReturn().getResponse().getCookie("BABALA_TOKEN");
    }
    @Test void administratorCanChangeOwnCredentialsWithReauthenticationAndSessionRevocation() throws Exception {
        assertEquals(1,users.countAdministrators());
        Cookie first=login("admin-account@example.test",TestSecrets.password()),second=login("admin-account@example.test",TestSecrets.password());
        mvc.perform(get("/api/auth/me").cookie(first)).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("SUPER_ADMIN")).andExpect(jsonPath("$.password").doesNotExist());
        mvc.perform(get("/api/admin/profile").cookie(first)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Platform Owner"));
        mvc.perform(get("/api/merchant/me").cookie(first)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/profile")).andExpect(status().isUnauthorized());
        var account=Map.of("email","ordinary-admin-test@example.test","phone","01055550001","fullName","Ordinary Customer","password",TestSecrets.password(),"role","SUPER_ADMIN","address",Map.of("addressName","Home","governorate","Cairo","city","Cairo","street","Test street"));
        mvc.perform(post("/api/auth/register/customer").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(account))).andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("CUSTOMER"));
        Cookie ordinary=login("ordinary-admin-test@example.test",TestSecrets.password());
        mvc.perform(get("/api/admin/profile").cookie(ordinary)).andExpect(status().isForbidden());
        String nextPassword="A1"+java.util.UUID.randomUUID().toString();
        var change=new HashMap<String,Object>(Map.of("name","Updated Owner","email","updated-admin@example.test","phone","01055550002","currentPassword",TestSecrets.password(),"newPassword",nextPassword));
        mvc.perform(put("/api/admin/profile").cookie(ordinary).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(change))).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/profile").cookie(first).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(change))).andExpect(status().isForbidden());
        change.put("currentPassword","incorrect-password");
        mvc.perform(put("/api/admin/profile").cookie(first).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(change))).andExpect(status().isBadRequest());
        change.put("currentPassword",TestSecrets.password());change.put("email","ordinary-admin-test@example.test");
        mvc.perform(put("/api/admin/profile").cookie(first).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(change))).andExpect(status().isConflict());
        change.put("email","updated-admin@example.test");change.put("newPassword","short");
        mvc.perform(put("/api/admin/profile").cookie(first).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(change))).andExpect(status().isBadRequest());
        change.put("newPassword",nextPassword);
        mvc.perform(put("/api/admin/profile").cookie(first).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(change))).andExpect(status().isNoContent());
        for(Cookie revoked:List.of(first,second))mvc.perform(get("/api/auth/me").cookie(revoked)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("identifier","admin-account@example.test","password",TestSecrets.password())))).andExpect(status().isUnauthorized());
        Cookie updated=login("updated-admin@example.test",nextPassword);
        login("01055550002",nextPassword);
        mvc.perform(get("/api/admin/profile").cookie(updated)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Updated Owner")).andExpect(jsonPath("$.email").value("updated-admin@example.test"));
        assertNotEquals(nextPassword,users.findByEmail("updated-admin@example.test").orElseThrow().getPassword());
        change.put("currentPassword",nextPassword);change.remove("newPassword");change.remove("phone");change.put("name","Owner Without Password Change");
        mvc.perform(put("/api/admin/profile").cookie(updated).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(change))).andExpect(status().isNoContent());
        Cookie unchanged=login("updated-admin@example.test",nextPassword);
        mvc.perform(get("/api/admin/profile").cookie(unchanged)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Owner Without Password Change")).andExpect(jsonPath("$.phone").isEmpty());
    }
}
