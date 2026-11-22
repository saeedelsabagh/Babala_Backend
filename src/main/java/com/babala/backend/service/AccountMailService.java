package com.babala.backend.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Service @RequiredArgsConstructor
public class AccountMailService {
 private final ObjectProvider<JavaMailSender> senders;
 @Value("${app.account-mail.enabled:false}") private boolean enabled;
 @Value("${app.account-mail.from:}") private String from;
 public boolean available() {return enabled&&!from.isBlank()&&senders.getIfAvailable()!=null;}
 public void requireAvailable() {if(!available())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Account email is temporarily unavailable");}
 public void sendCode(String recipient,String subject,String body){
  requireAvailable();
  try{
   var sender=senders.getObject();String domain=new jakarta.mail.internet.InternetAddress(from,true).getAddress().split("@",2)[1];
   var message=new jakarta.mail.internet.MimeMessage(sender.createMimeMessage().getSession()){
    @Override protected void updateMessageID()throws jakarta.mail.MessagingException{setHeader("Message-ID","<"+java.util.UUID.randomUUID()+"@"+domain+">");}
   };
   var helper=new org.springframework.mail.javamail.MimeMessageHelper(message,false,"UTF-8");helper.setFrom(from);helper.setTo(recipient);helper.setSubject(subject);helper.setText(body,false);message.setSentDate(new java.util.Date());message.saveChanges();sender.send(message);
  }catch(jakarta.mail.MessagingException error){throw new org.springframework.mail.MailPreparationException(error);}
 }
}
