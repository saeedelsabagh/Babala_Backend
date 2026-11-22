package com.babala.backend;
import java.security.SecureRandom;
import java.util.Base64;
final class TestSecrets {
    private static final String JWT=random(48);
    private static final String PASSWORD="A1"+random(18);
    private TestSecrets() {}
    static String jwtSecret() { return JWT; }
    static String password() { return PASSWORD; }
    private static String random(int bytes) { byte[] value=new byte[bytes];new SecureRandom().nextBytes(value);return Base64.getUrlEncoder().withoutPadding().encodeToString(value); }
}
