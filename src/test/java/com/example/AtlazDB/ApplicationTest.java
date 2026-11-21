package com.example.AtlazDB;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import com.example.AtlazDB.controller.GlobalExceptionHandler;
import com.example.AtlazDB.controller.VehicleController;

@SpringBootTest
@ActiveProfiles("test")
class ApplicationTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void shouldLoadTheApplicationContext() {
        assertThat(context.getBeansOfType(VehicleController.class)).hasSize(1);
        assertThat(context.getBeansOfType(GlobalExceptionHandler.class)).hasSize(1);
    }
}
