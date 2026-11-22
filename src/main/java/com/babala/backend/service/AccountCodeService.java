package com.babala.backend.service;
import com.babala.backend.entity.*;
import com.babala.backend.repository.*;
import com.babala.backend.exception.InvalidRecoveryCodeException;
import com.babala.backend.security.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.github.benmanes.caffeine.cache.*;
import java.security.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
@Service @RequiredArgsConstructor @Transactional
public class AccountCodeService {
 private final UserRepository users;
 private final AccountActionTokenRepository tokens;
 private final AuthSessionRepository sessions;
 private final PasswordEncoder encoder;
 private final PasswordPolicy passwords;
 private final AccountMailService mail;
 @Value("${app.security.jwt-secret}") private String secret;
 private final SecureRandom random=new SecureRandom();
 private final Cache<String,Boolean> cooldown=Caffeine.newBuilder().maximumSize(10000).expireAfterWrite(Duration.ofMinutes(1)).build();
 public void issue(String email){
  var found=users.findByEmail(email);if(found.isEmpty())return;
  var user=users.lockById(found.get().getId()).orElseThrow();if(!Boolean.TRUE.equals(user.getActive())||user.getDeletedAt()!=null)return;
  String key=hash(email,"");if(cooldown.asMap().putIfAbsent(key,true)!=null)return;
  try{
   String code=String.format(Locale.ROOT,"%08d",random.nextInt(100000000));
   var previous=tokens.lockResetForUser(user.getId());while(previous.isPresent()&&previous.get().getTokenHash().equals(hash(email,code)))code=String.format(Locale.ROOT,"%08d",random.nextInt(100000000));
   tokens.deletePurpose(user.getId(),"RESET_PASSWORD");var token=new AccountActionToken();token.setUser(user);token.setEmail(email);token.setPurpose("RESET_PASSWORD");token.setTokenHash(hash(email,code));token.setCreatedAt(Instant.now());token.setExpiresAt(Instant.now().plus(Duration.ofMinutes(15)));tokens.saveAndFlush(token);
   mail.sendCode(email,"Babala - Password reset code","Your Babala password reset code is: "+code+"\n\nEnter this code on the Babala password reset page. It expires in 15 minutes and can only be used once. Never share this code. If you did not request a password reset, ignore this email.");
  }catch(RuntimeException error){cooldown.invalidate(key);throw error;}
 }
 @Transactional(noRollbackFor=InvalidRecoveryCodeException.class)
 public void reset(String email,String code,String password){
  passwords.validate(password);
  var found=users.findByEmail(email);if(found.isEmpty())throw new InvalidRecoveryCodeException();
  var user=users.lockById(found.get().getId()).orElseThrow(InvalidRecoveryCodeException::new);
  var token=tokens.lockResetForUser(user.getId()).orElseThrow(InvalidRecoveryCodeException::new);
  if(!Boolean.TRUE.equals(user.getActive())||user.getDeletedAt()!=null||!token.getEmail().equals(user.getEmail())||!token.getExpiresAt().isAfter(Instant.now())||token.getFailedAttempts()>=5)throw new InvalidRecoveryCodeException();
  if(!MessageDigest.isEqual(hash(email,code).getBytes(StandardCharsets.US_ASCII),token.getTokenHash().getBytes(StandardCharsets.US_ASCII))){token.setFailedAttempts(token.getFailedAttempts()+1);throw new InvalidRecoveryCodeException();}
  user.setPassword(encoder.encode(password));user.setVerified(true);sessions.revokeForUser(user.getId());tokens.deleteForUser(user.getId());
 }
 private String hash(String email,String code){try{var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return HexFormat.of().formatHex(mac.doFinal(("account-recovery-code\0"+email+"\0"+code).getBytes(StandardCharsets.UTF_8)));}catch(GeneralSecurityException error){throw new IllegalStateException(error);}}
}
