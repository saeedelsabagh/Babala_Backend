package com.babala.backend.controller;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequiredArgsConstructor
public class HealthController {
    private final DataSource dataSource;

    @GetMapping("/api/health")
    public ResponseEntity<Map<String,String>> health() {
        try(var connection=dataSource.getConnection();var statement=connection.createStatement()) {
            statement.setQueryTimeout(1);
            try(var result=statement.executeQuery("SELECT 1")) {
                if(result.next()&&result.getInt(1)==1)return ResponseEntity.ok(Map.of("status","UP"));
            }
        } catch(SQLException ignored) {
            // Report readiness only; never expose database addresses or credentials.
        }
        return ResponseEntity.status(503).body(Map.of("status","DOWN"));
    }
}
