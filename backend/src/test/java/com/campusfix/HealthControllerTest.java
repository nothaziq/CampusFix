package com.campusfix.api;

import static org.junit.Assert.assertEquals;

import java.util.Map;
import org.junit.Test;

public class HealthControllerTest {

    @Test
    public void healthReturnsStatusUp() {
        HealthController controller = new HealthController();

        Map<String, String> response = controller.health();

        assertEquals("UP", response.get("status"));
    }
}