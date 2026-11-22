package com.babala.backend;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
@EnabledIfEnvironmentVariable(named="BABALA_TEST_ADMIN_MYSQL_URL",matches=".+")
class LocalMySqlAdminAnalyticsTest extends AdminAnalyticsIntegrationTest {
 @DynamicPropertySource static void database(DynamicPropertyRegistry registry){
  registry.add("spring.datasource.url",()->System.getenv("BABALA_TEST_ADMIN_MYSQL_URL"));registry.add("spring.datasource.username",()->"root");registry.add("spring.datasource.password",()->"");registry.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");registry.add("spring.flyway.enabled",()->"true");registry.add("spring.jpa.hibernate.ddl-auto",()->"validate");
 }
}
