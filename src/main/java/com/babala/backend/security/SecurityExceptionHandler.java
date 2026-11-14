package com.babala.backend.security;
import com.babala.backend.dto.common.ApiErrorResponse;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
@Component @RequiredArgsConstructor
public class SecurityExceptionHandler implements AuthenticationEntryPoint,AccessDeniedHandler {
    private final ObjectMapper mapper;
    @Override public void commence(HttpServletRequest request,HttpServletResponse response,AuthenticationException ex) throws IOException {
        write(request,response,401,"Unauthorized","Please log in");
    }
    @Override public void handle(HttpServletRequest request,HttpServletResponse response,AccessDeniedException ex) throws IOException {
        write(request,response,403,"Forbidden","Access denied or missing CSRF token");
    }
    public void write(HttpServletRequest request,HttpServletResponse response,int status,String error,String message) throws IOException {
        response.setStatus(status);response.setContentType("application/json;charset=UTF-8");
        mapper.writeValue(response.getWriter(),new ApiErrorResponse(LocalDateTime.now(),status,error,message,request.getRequestURI(),Map.of()));
    }
}
