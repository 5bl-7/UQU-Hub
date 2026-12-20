package edu.uqu.hub.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HealthControllerTest {
    @Test
    void healthEndpointReturnsUp() {
        Map<String, String> result = new HealthController().health();
        assertEquals("UP", result.get("status"));
        assertEquals("UQU-Hub", result.get("application"));
    }
}
