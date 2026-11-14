package com.babala.backend;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication
public class BabalaBackendApplication {
 public static void main(String[] args) { java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Africa/Cairo")); SpringApplication.run(BabalaBackendApplication.class, args); }
}
