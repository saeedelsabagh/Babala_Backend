package com.babala.backend.service;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@Service
public class AccountMailDispatcher {
 private final AccountMailService mail;
 private final AccountCodeService codes;
 private final ThreadPoolTaskExecutor executor;
 private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(AccountMailDispatcher.class);
 public AccountMailDispatcher(AccountMailService mail,AccountCodeService codes,@Qualifier("accountMailExecutor") ThreadPoolTaskExecutor executor) {this.mail=mail;this.codes=codes;this.executor=executor;}
 public void request(String email) {
  mail.requireAvailable();
  try {executor.execute(()->{try{String address=email.trim().toLowerCase(java.util.Locale.ROOT);codes.issue(address);}catch(Exception failure){log.warn("Account email delivery failed; category={}",failure.getClass().getSimpleName());}});}
  catch(TaskRejectedException ignored){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Account email is temporarily unavailable");}
 }
}
