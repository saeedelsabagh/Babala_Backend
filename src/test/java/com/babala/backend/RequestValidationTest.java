package com.babala.backend;
import com.babala.backend.dto.order.*;
import com.babala.backend.dto.product.CreateProductRequest;
import com.babala.backend.entity.FulfillmentType;
import jakarta.validation.*;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class RequestValidationTest {
 static ValidatorFactory factory;
 static Validator validator;
 @BeforeAll static void setup() { factory=Validation.buildDefaultValidatorFactory(); validator=factory.getValidator(); }
 @AfterAll static void close() { factory.close(); }
 CreateOrderItemRequest item() { return new CreateOrderItemRequest(1L, new BigDecimal("0.001")); }
 CreateOrderRequest order(FulfillmentType type, Long address, List<CreateOrderItemRequest> items) {
  return new CreateOrderRequest(1L,1L,type,address,items,null);
 }
 @Test void requiresUnitNameAndPositiveCategory() {
  assertFalse(validator.validate(new CreateProductRequest("P",null,BigDecimal.ONE,null,null)).isEmpty());
  assertFalse(validator.validate(new CreateProductRequest("P"," ",BigDecimal.ONE,-1L,null)).isEmpty());
  assertTrue(validator.validate(new CreateProductRequest("P","kg",BigDecimal.ZERO,null,null)).isEmpty());
 }
 @Test void validatesShippingAndPickup() {
  assertFalse(validator.validate(order(FulfillmentType.SHIPPING,null,List.of(item()))).isEmpty());
  assertFalse(validator.validate(order(FulfillmentType.PICKUP,1L,List.of(item()))).isEmpty());
  assertFalse(validator.validate(order(FulfillmentType.SHIPPING,-1L,List.of(item()))).isEmpty());
  assertTrue(validator.validate(order(FulfillmentType.SHIPPING,1L,List.of(item()))).isEmpty());
  assertTrue(validator.validate(order(FulfillmentType.PICKUP,null,List.of(item()))).isEmpty());
 }
 @Test void validatesItemsAndPrecision() {
  assertFalse(validator.validate(order(FulfillmentType.PICKUP,null,Arrays.asList((CreateOrderItemRequest)null))).isEmpty());
  assertFalse(validator.validate(order(FulfillmentType.PICKUP,null,List.of())).isEmpty());
  assertFalse(validator.validate(order(FulfillmentType.PICKUP,null,Collections.nCopies(101,item()))).isEmpty());
  assertFalse(validator.validate(order(FulfillmentType.PICKUP,null,List.of(new CreateOrderItemRequest(1L,new BigDecimal("0.0001"))))).isEmpty());
 }
}
