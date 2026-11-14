package com.babala.backend.security;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.*;
@Service
public class JwtService {
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final Duration lifetime;
    public JwtService(@Value("${app.security.jwt-secret}") String secret,@Value("${app.security.token-hours:2}") long hours) {
        byte[] bytes=secret.getBytes(StandardCharsets.UTF_8);
        if(bytes.length<32)throw new IllegalStateException("JWT_SECRET must contain at least 32 bytes");
        var key=new SecretKeySpec(bytes,"HmacSHA256");
        encoder=new NimbusJwtEncoder(new ImmutableSecret<>(key));
        var verifier=NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        verifier.setJwtValidator(JwtValidators.createDefaultWithIssuer("babala"));
        decoder=verifier;
        lifetime=Duration.ofHours(hours);
    }
    public Instant expiresAt() { return Instant.now().plus(lifetime); }
    public String create(Long userId,String sessionId,Instant expiresAt) {
        var claims=JwtClaimsSet.builder().issuer("babala").subject(userId.toString()).id(sessionId)
            .issuedAt(Instant.now()).expiresAt(expiresAt).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
    }
    public Jwt verify(String token) { return decoder.decode(token); }
}
