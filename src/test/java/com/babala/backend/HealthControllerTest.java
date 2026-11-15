package com.babala.backend;

import com.babala.backend.controller.HealthController;
import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HealthControllerTest {
    @Test void databaseFailureReturnsUnavailableWithoutConnectionDetails() throws Exception {
        var source=mock(DataSource.class);
        when(source.getConnection()).thenThrow(new SQLException("private connection details"));
        var response=new HealthController(source).health();
        assertEquals(503,response.getStatusCode().value());
        assertEquals(Map.of("status","DOWN"),response.getBody());
    }
}
