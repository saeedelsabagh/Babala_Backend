package com.babala.backend.security;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import java.time.*;
@Component
public class SessionCookie {
    public static final String NAME="BABALA_TOKEN";
    private final boolean secure;
    public SessionCookie(@Value("${app.security.secure-cookies:false}") boolean secure) { this.secure=secure; }
    public void set(HttpServletResponse response,String token,Instant expiresAt) {
        response.addHeader(HttpHeaders.SET_COOKIE,ResponseCookie.from(NAME,token).httpOnly(true).secure(secure)
            .sameSite("Lax").path("/").maxAge(Duration.between(Instant.now(),expiresAt)).build().toString());
    }
    public void clear(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE,ResponseCookie.from(NAME,"").httpOnly(true).secure(secure)
            .sameSite("Lax").path("/").maxAge(0).build().toString());
    }
    public String read(HttpServletRequest request) {
        String authorization=request.getHeader(HttpHeaders.AUTHORIZATION);
        if(authorization!=null&&authorization.startsWith("Bearer "))return authorization.substring(7);
        if(request.getCookies()!=null)for(Cookie cookie:request.getCookies())if(NAME.equals(cookie.getName()))return cookie.getValue();
        return null;
    }
}
