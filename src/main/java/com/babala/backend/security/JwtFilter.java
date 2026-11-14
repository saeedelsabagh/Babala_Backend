package com.babala.backend.security;
import com.babala.backend.repository.AuthSessionRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Instant;
@Component @RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final SessionCookie cookies;
    private final CustomUserDetailsService details;
    private final AuthSessionRepository sessions;
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        String token=cookies.read(request);
        if(token!=null) {
            try {
                var claims=jwt.verify(token);
                Long userId=Long.valueOf(claims.getSubject());
                if(sessions.existsByIdAndUserIdAndExpiresAtAfter(claims.getId(),userId,Instant.now())) {
                    UserPrincipal user=details.loadById(userId);
                    if(user.isEnabled()) {
                        var context=SecurityContextHolder.createEmptyContext();
                        context.setAuthentication(new UsernamePasswordAuthenticationToken(user,null,user.getAuthorities()));
                        SecurityContextHolder.setContext(context);
                        request.setAttribute("authSessionId",claims.getId());
                    }
                }
            } catch(JwtException|IllegalArgumentException|UsernameNotFoundException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request,response);
    }
}
