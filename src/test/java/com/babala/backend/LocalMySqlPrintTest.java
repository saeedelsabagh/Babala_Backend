package com.babala.backend;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
@EnabledIfEnvironmentVariable(named="BABALA_TEST_PRINT_MYSQL_URL",matches=".+")
class LocalMySqlPrintTest extends PrintApiIntegrationTest {
 @DynamicPropertySource static void database(DynamicPropertyRegistry r){
  r.add("spring.datasource.url",()->System.getenv("BABALA_TEST_PRINT_MYSQL_URL"));
  r.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");
  r.add("spring.datasource.username",()->System.getenv().getOrDefault("BABALA_TEST_MYSQL_USER","root"));
  r.add("spring.datasource.password",()->System.getenv().getOrDefault("BABALA_TEST_MYSQL_PASSWORD",""));
  r.add("spring.flyway.enabled",()->"true");r.add("spring.jpa.hibernate.ddl-auto",()->"validate");
 }
}
