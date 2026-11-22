package com.babala.backend;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:mailconfig;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=","spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop","MAIL_HOST=smtp.gmail.com","MAIL_PORT=465","MAIL_SSL=true","MAIL_STARTTLS=false","MAIL_FROM=sender@gmail.com"})
class MailConfigurationTest {
 @Autowired JavaMailSender mail;
 @DynamicPropertySource static void secrets(DynamicPropertyRegistry registry){registry.add("app.security.jwt-secret",TestSecrets::jwtSecret);}
 @Test void gmailUsesDirectSslAndGeneratesAnInternetMessageId()throws Exception{
  var sender=(JavaMailSenderImpl)mail;
  assertEquals(465,sender.getPort());
  assertEquals("true",sender.getJavaMailProperties().getProperty("mail.smtp.ssl.enable"));
  assertEquals("false",sender.getJavaMailProperties().getProperty("mail.smtp.starttls.enable"));
  assertEquals("true",sender.getJavaMailProperties().getProperty("mail.smtp.ssl.checkserveridentity"));
  var message=sender.createMimeMessage();message.setFrom("sender@gmail.com");message.setSubject("Mail format test","UTF-8");message.setText("Account email test","UTF-8");message.saveChanges();
  assertTrue(message.getMessageID().endsWith("@gmail.com>"),"Message-ID should use the configured sender domain, not a local computer hostname");
 }
}
