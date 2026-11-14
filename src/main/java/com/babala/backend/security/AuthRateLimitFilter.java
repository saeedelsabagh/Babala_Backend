package com.babala.backend.security;
import com.github.benmanes.caffeine.cache.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
@Component @RequiredArgsConstructor
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private final SecurityExceptionHandler errors;
    // Bound memory and expire counters, instead of keeping every IP forever.
    private final Cache<String,AtomicInteger> attempts=Caffeine.newBuilder().maximumSize(10000)
        .expireAfterWrite(Duration.ofMinutes(1)).build();
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        String path=request.getServletPath();
        if("POST".equals(request.getMethod())&&(path.equals("/api/auth/login")||path.startsWith("/api/auth/register/"))) {
            int count=attempts.get(request.getRemoteAddr(),key -> new AtomicInteger()).incrementAndGet();
            if(count>30) {
                response.setHeader("Retry-After","60");
                errors.write(request,response,429,"Too Many Requests","Too many login or registration attempts; try again in one minute");
                return;
            }
        }
        chain.doFilter(request,response);
    }
}
