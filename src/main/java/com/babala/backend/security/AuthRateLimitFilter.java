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
        boolean guest="POST".equals(request.getMethod())&&path.matches("/api/public/stores/[^/]+/orders");
        if(guest||"POST".equals(request.getMethod())&&(path.equals("/api/auth/login")||path.equals("/api/merchant/print-device")||path.startsWith("/api/auth/register/")||java.util.Set.of("/api/auth/forgot-password-code","/api/auth/reset-password-code").contains(path))||"PUT".equals(request.getMethod())&&path.equals("/api/admin/profile")) {
            int count=attempts.get((guest?"guest:":"auth:")+request.getRemoteAddr(),key -> new AtomicInteger()).incrementAndGet();
            if(count>(guest?5:30)) {
                response.setHeader("Retry-After","60");
                errors.write(request,response,429,"Too Many Requests","Too many login or registration attempts; try again in one minute");
                return;
            }
        }
        chain.doFilter(request,response);
    }
}
