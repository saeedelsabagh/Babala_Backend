package com.babala.backend;
import com.babala.backend.security.PasswordPolicy;
import com.babala.backend.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PasswordPolicyTest {
 @Test void requiresEightCharactersWithLettersAndNumbersAndBoundsBcryptBytes(){
  var policy=new PasswordPolicy();
  for(String value:java.util.List.of("","abc1234","123456789","abcdefgh","!!!!!!12","a1"+"x".repeat(71),"ح1"+"ح".repeat(40)))assertThrows(BusinessRuleException.class,()->policy.validate(value));
  for(String value:java.util.List.of("abcde123","كلمةمرور١","a1"+"x".repeat(70)))assertDoesNotThrow(()->policy.validate(value));
 }
}
