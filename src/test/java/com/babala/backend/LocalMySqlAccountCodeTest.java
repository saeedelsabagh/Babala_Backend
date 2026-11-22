package com.babala.backend;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
@EnabledIfEnvironmentVariable(named="BABALA_TEST_CODE_MYSQL_URL",matches=".+")
class LocalMySqlAccountCodeTest extends AccountCodeIntegrationTest {
 @DynamicPropertySource static void database(DynamicPropertyRegistry r){r.add("spring.datasource.url",()->System.getenv("BABALA_TEST_CODE_MYSQL_URL"));r.add("spring.datasource.username",()->"root");r.add("spring.datasource.password",()->"");r.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");r.add("spring.flyway.enabled",()->"true");r.add("spring.jpa.hibernate.ddl-auto",()->"validate");}
}
