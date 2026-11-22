package com.babala.backend;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.ObjectProvider;
import com.babala.backend.service.AccountMailService;
import jakarta.mail.*;
import jakarta.mail.internet.MimeMessage;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class RecoveryCodeMailFormatTest {
 @Test void codeMailUsesTheDeliveredMessageFormatWithoutLocalLinks()throws Exception{
  var sender=mock(JavaMailSender.class);@SuppressWarnings("unchecked") ObjectProvider<JavaMailSender> provider=mock(ObjectProvider.class);when(provider.getIfAvailable()).thenReturn(sender);when(provider.getObject()).thenReturn(sender);when(sender.createMimeMessage()).thenAnswer(inv->new MimeMessage(Session.getInstance(new java.util.Properties())));
  var mail=new AccountMailService(provider);org.springframework.test.util.ReflectionTestUtils.setField(mail,"enabled",true);org.springframework.test.util.ReflectionTestUtils.setField(mail,"from","sender@gmail.com");
  mail.sendCode("recipient@example.test","Babala - Password reset code","Your code: 01234567. Expires in 15 minutes.");var capture=org.mockito.ArgumentCaptor.forClass(MimeMessage.class);verify(sender).send(capture.capture());var message=capture.getValue();assertTrue(message.getMessageID().matches("<[a-f0-9-]{36}@gmail.com>"));assertEquals("recipient@example.test",message.getRecipients(Message.RecipientType.TO)[0].toString());assertEquals("Your code: 01234567. Expires in 15 minutes.",message.getContent());assertEquals("7bit",message.getHeader("Content-Transfer-Encoding",null));
 }
}
