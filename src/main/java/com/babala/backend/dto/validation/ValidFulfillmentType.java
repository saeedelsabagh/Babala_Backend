package com.babala.backend.dto.validation;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;
@Documented
@Constraint(validatedBy = FulfillmentTypeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidFulfillmentType {
 String message() default "Fulfillment type must be SHIPPING or PICKUP";
 Class<?>[] groups() default {};
 Class<? extends Payload>[] payload() default {};
}
