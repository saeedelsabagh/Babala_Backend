package com.babala.backend;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.sql.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
@Testcontainers(disabledWithoutDocker=true)
class SchemaIntegrationTest {
 @Container static final MySQLContainer mysql=new MySQLContainer("mysql:8.4");
 @DynamicPropertySource static void database(DynamicPropertyRegistry r) {
  r.add("app.security.jwt-secret",TestSecrets::jwtSecret);
  r.add("spring.datasource.url",mysql::getJdbcUrl);
  r.add("spring.datasource.username",mysql::getUsername);
  r.add("spring.datasource.password",mysql::getPassword);
 }
 @Test void rejectsCrossMerchantProductsAndNegativeStock() throws Exception {
  try(Connection c=DriverManager.getConnection(mysql.getJdbcUrl(),mysql.getUsername(),mysql.getPassword()); Statement s=c.createStatement()) {
   s.executeUpdate("INSERT INTO users (id,email,password,is_active,is_verified) VALUES (1,'one@test.example','hash',1,0),(2,'two@test.example','hash',1,0)");
   s.executeUpdate("INSERT INTO merchants (id,user_id,merchant_code,business_name,governorate,city,street,is_active) VALUES (1,1,'M1','One','G','C','S',1),(2,2,'M2','Two','G','C','S',1)");
   s.executeUpdate("INSERT INTO categories (id,merchant_id,name,active) VALUES (1,1,'Category',1)");
   assertThrows(SQLException.class,()->s.executeUpdate("INSERT INTO products (merchant_id,category_id,name,price,unit_name,available) VALUES (2,1,'Wrong owner',1,'kg',1)"));
   s.executeUpdate("INSERT INTO products (id,merchant_id,category_id,name,price,unit_name,available) VALUES (1,1,1,'Product',1,'kg',1)");
   assertThrows(SQLException.class,()->s.executeUpdate("INSERT INTO merchant_stock (merchant_id,product_id,quantity) VALUES (1,1,-1)"));
   assertThrows(SQLException.class,()->s.executeUpdate("INSERT INTO merchant_stock (merchant_id,product_id,quantity) VALUES (2,1,1)"));
  }
 }
}
