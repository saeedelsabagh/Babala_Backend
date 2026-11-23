package com.babala.backend.printing;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.github.benmanes.caffeine.cache.*;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
@Configuration
public class PrintSecurity {
 @Bean @Order(1) SecurityFilterChain printChain(HttpSecurity http,PrintCredentials credentials)throws Exception{
  var limits=Caffeine.newBuilder().maximumSize(10000).expireAfterWrite(Duration.ofMinutes(1)).<String,AtomicInteger>build();
  return http.securityMatcher("/api/print-agent/**").csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/api/print-agent/refresh").permitAll().anyRequest().hasRole("PRINT_DEVICE"))
   .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.sendError(401)).accessDeniedHandler((req,res,ex)->res.sendError(403)))
   .addFilterBefore((jakarta.servlet.Filter)(req,res,chain)->{var request=(jakarta.servlet.http.HttpServletRequest)req;if(request.getRequestURI().equals(request.getContextPath()+"/api/print-agent/refresh")&&limits.get(request.getRemoteAddr(),k->new AtomicInteger()).incrementAndGet()>30){((jakarta.servlet.http.HttpServletResponse)res).setStatus(429);return;}chain.doFilter(req,res);},UsernamePasswordAuthenticationFilter.class)
   .addFilterBefore(new PrintDeviceFilter(credentials),UsernamePasswordAuthenticationFilter.class).build();
 }
}
