package com.babala.backend;
import com.babala.backend.dto.order.CreateOrderRequest;
import com.babala.backend.exception.GlobalExceptionHandler;
import jakarta.validation.Valid;
import org.junit.jupiter.api.*;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class RequestErrorHandlingTest {
 MockMvc mvc;
 @BeforeEach void setup() {
  mvc=MockMvcBuilders.standaloneSetup(new Endpoint()).setControllerAdvice(new GlobalExceptionHandler()).build();
 }
 @RestController static class Endpoint {
  @PostMapping("/orders") void create(@Valid @RequestBody CreateOrderRequest request) {}
  @GetMapping("/orders/{id}") void get(@PathVariable Long id) {}
  @PostMapping("/stock") void stock() { throw new OptimisticLockingFailureException("internal details"); }
 }
 @Test void malformedJsonAndInvalidEnumsReturn400() throws Exception {
  mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content("{"))
   .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
  mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content("{\"fulfillmentType\":\"INVALID\"}"))
   .andExpect(status().isBadRequest());
 }
 @Test void invalidPathParameterReturns400() throws Exception {
  mvc.perform(get("/orders/invalid")).andExpect(status().isBadRequest());
 }
 @Test void concurrentStockWriteReturns409WithoutInternalDetails() throws Exception {
  mvc.perform(post("/stock")).andExpect(status().isConflict())
   .andExpect(jsonPath("$.message").value("Data conflicts with existing records or was updated concurrently"));
 }
}
