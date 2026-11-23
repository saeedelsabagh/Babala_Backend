package com.babala.backend.printing;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.io.IOException;
import java.util.List;
public class PrintDeviceFilter extends OncePerRequestFilter {
 private final PrintCredentials credentials;
 public PrintDeviceFilter(PrintCredentials credentials){this.credentials=credentials;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws IOException,ServletException{
  if(!req.getRequestURI().equals(req.getContextPath()+"/api/print-agent/refresh")){
   try{String header=req.getHeader("Authorization");if(header==null||!header.startsWith("Bearer pa_"))throw new IllegalArgumentException();var device=credentials.authenticate(header.substring(7));var context=SecurityContextHolder.createEmptyContext();context.setAuthentication(new UsernamePasswordAuthenticationToken(device,null,List.of(new SimpleGrantedAuthority("ROLE_PRINT_DEVICE"))));SecurityContextHolder.setContext(context);}
   catch(Exception ex){res.setStatus(401);res.setContentType("application/json");res.getWriter().write("{\"message\":\"Print device authorization expired\"}");return;}
  }
  chain.doFilter(req,res);
 }
}
