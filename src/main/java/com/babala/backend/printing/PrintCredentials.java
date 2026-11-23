package com.babala.backend.printing;
import com.babala.backend.service.CurrentUserService;
import com.babala.backend.repository.MerchantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.*;
@Service @RequiredArgsConstructor @Transactional
public class PrintCredentials {
 private final PrintDeviceRepository devices;
 private final PrintJobRepository jobs;
 private final MerchantRepository merchants;
 private final CurrentUserService current;
 private final ApplicationEventPublisher events;
 @Value("${app.security.jwt-secret}") private String secret;
 public static String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}}
 private String random(){byte[] value=new byte[32];new SecureRandom().nextBytes(value);return Base64.getUrlEncoder().withoutPadding().encodeToString(value);}
 private String derive(String purpose,String token,String nonce){try{var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(("babala-print-"+purpose+"\n"+token+"\n"+nonce).getBytes(StandardCharsets.UTF_8)));}catch(GeneralSecurityException ex){throw new IllegalStateException(ex);}}
 private boolean valid(PrintDevice d){var m=d.getMerchant();var u=m.getUser();return !d.isRevoked()&&Boolean.TRUE.equals(m.getActive())&&m.getDeletedAt()==null&&Boolean.TRUE.equals(u.getActive())&&u.getDeletedAt()==null&&hash(u.getPassword()).equals(d.getCredentialStamp());}
 private ResponseStatusException unauthorized(){return new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Print device authorization expired");}
 public PrintContracts.Tokens register(String name){
  var merchant=merchants.lockForPrinting(current.merchant().getId()).orElseThrow();
  var device=devices.forMerchant(merchant.getId()).orElseGet(PrintDevice::new);
  if(device.getId()==null){device.setId(UUID.randomUUID().toString());device.setMerchant(merchant);}
  resetInFlight(merchant.getId());device.setEpoch(device.getEpoch()+1);device.setName(name.trim());device.setRevoked(false);device.setPreviousRefreshHash(null);device.setRefreshRequestId(null);device.setCredentialStamp(hash(merchant.getUser().getPassword()));
  return issue(device,"pa_"+random(),"pr_"+random());
 }
 private PrintContracts.Tokens issue(PrintDevice device,String access,String refresh){device.setAccessHash(hash(access));device.setRefreshHash(hash(refresh));device.setAccessExpiresAt(Instant.now().plusSeconds(900));device.setRefreshExpiresAt(Instant.now().plus(Duration.ofDays(30)));devices.saveAndFlush(device);events.publishEvent(new PrintContracts.Wake(device.getMerchant().getId()));return tokens(device,access,refresh);}
 private PrintContracts.Tokens tokens(PrintDevice d,String a,String r){return new PrintContracts.Tokens(d.getId(),d.getMerchant().getBusinessName(),a,r,d.getAccessExpiresAt(),d.getRefreshExpiresAt());}
 public PrintContracts.Tokens refresh(PrintContracts.Refresh input){
  var initial=devices.refresh(hash(input.refreshToken())).orElseThrow(this::unauthorized);
  var device=devices.locked(initial.getId()).orElseThrow(this::unauthorized);
  if(!valid(device)||!device.getRefreshExpiresAt().isAfter(Instant.now()))throw unauthorized();
  String access="pa_"+derive("access",input.refreshToken(),input.requestId()),refresh="pr_"+derive("refresh",input.refreshToken(),input.requestId());
  if(hash(input.refreshToken()).equals(device.getRefreshHash())){device.setPreviousRefreshHash(device.getRefreshHash());device.setRefreshRequestId(input.requestId());return issue(device,access,refresh);}
  if(hash(input.refreshToken()).equals(device.getPreviousRefreshHash())&&input.requestId().equals(device.getRefreshRequestId())&&hash(access).equals(device.getAccessHash()))return tokens(device,access,refresh);
  throw unauthorized();
 }
 @Transactional(readOnly=true) public PrintContracts.Device authenticate(String access){var d=devices.findByAccessHash(hash(access)).orElseThrow(this::unauthorized);if(!valid(d)||!d.getAccessExpiresAt().isAfter(Instant.now()))throw unauthorized();return new PrintContracts.Device(d.getId(),d.getMerchant().getId(),d.getEpoch(),d.getAccessHash(),d.getAccessExpiresAt());}
 @Transactional(readOnly=true) public boolean isCurrent(PrintContracts.Device principal){return devices.findById(principal.id()).filter(d->valid(d)&&d.getEpoch()==principal.epoch()&&d.getAccessHash().equals(principal.accessHash())&&d.getAccessExpiresAt().isAfter(Instant.now())).isPresent();}
 public PrintDevice lock(PrintContracts.Device principal){var d=devices.locked(principal.id()).orElseThrow(this::unauthorized);if(!valid(d)||!d.getAccessHash().equals(principal.accessHash())||!d.getAccessExpiresAt().isAfter(Instant.now())||d.getEpoch()!=principal.epoch())throw unauthorized();return d;}
 public void revoke(){var d=devices.forMerchant(current.merchant().getId());d.ifPresent(device->{device.setRevoked(true);device.setEpoch(device.getEpoch()+1);resetInFlight(device.getMerchant().getId());events.publishEvent(new PrintContracts.Wake(device.getMerchant().getId()));});}
 private void resetInFlight(Long merchant){for(var job:jobs.pending(merchant,List.of("CLAIMED","PRINTING"),org.springframework.data.domain.Pageable.unpaged())){job.setStatus(job.getStatus().equals("PRINTING")?"UNCERTAIN":"PENDING");job.setLastError("DEVICE_REPLACED");}}
}
