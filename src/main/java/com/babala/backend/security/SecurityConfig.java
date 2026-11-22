package com.babala.backend.security;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.*;
import org.springframework.web.cors.*;
import java.util.*;
@Configuration @EnableMethodSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean AuthenticationManager authenticationManager(CustomUserDetailsService users,PasswordEncoder encoder) {
        var provider=new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http,JwtFilter jwt,AuthRateLimitFilter rateLimit,SecurityExceptionHandler errors,@org.springframework.beans.factory.annotation.Qualifier("cors") CorsConfigurationSource corsSource) throws Exception {
        return http.cors(cors -> cors.configurationSource(corsSource))
            .csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.requestMatchers("/api/health","/api/auth/csrf","/api/auth/login","/api/auth/register/**","/api/auth/forgot-password-code","/api/auth/reset-password-code","/error").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/public/stores","/api/public/stores/*","/api/public/stores/*/products","/api/public/stores/*/settings").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.POST,"/api/public/stores/*/orders").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex.authenticationEntryPoint(errors).accessDeniedHandler(errors))
            .logout(logout -> logout.disable())
            .addFilterBefore(rateLimit,UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwt,UsernamePasswordAuthenticationFilter.class).build();
    }
    // The security chain runs these filters; disable duplicate servlet registration.
    @Bean FilterRegistrationBean<JwtFilter> jwtRegistration(JwtFilter filter) {
        var registration=new FilterRegistrationBean<>(filter);registration.setEnabled(false);return registration;
    }
    @Bean FilterRegistrationBean<AuthRateLimitFilter> rateRegistration(AuthRateLimitFilter filter) {
        var registration=new FilterRegistrationBean<>(filter);registration.setEnabled(false);return registration;
    }
    @Bean CorsConfigurationSource cors(@Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String origins) {
        var config=new CorsConfiguration();config.setAllowedOrigins(Arrays.asList(origins.split(",")));
        config.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type","Authorization","X-XSRF-TOKEN"));config.setAllowCredentials(true);
        var source=new UrlBasedCorsConfigurationSource();source.registerCorsConfiguration("/**",config);return source;
    }
}
