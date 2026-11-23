package com.babala.backend.dto.validation;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Set;
public class FulfillmentTypeValidator implements ConstraintValidator<ValidFulfillmentType,String> {
 private static final Set<String> ALLOWED = Set.of("SHIPPING","PICKUP","DINE_IN");
 @Override public boolean isValid(String value, ConstraintValidatorContext context) {
  return value == null || ALLOWED.contains(value.toUpperCase(java.util.Locale.ROOT));
 }
}
