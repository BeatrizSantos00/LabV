package com.example.AtlazDB.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.example.AtlazDB.dto.DashboardResponseDTO;
import com.example.AtlazDB.service.DashboardService;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private DashboardService service;

    @InjectMocks
    private DashboardController controller;

    @Test
    void shouldReturnTheDashboard() {
        DashboardResponseDTO dashboard = new DashboardResponseDTO(null);
        when(service.getDashboard()).thenReturn(dashboard);

        ResponseEntity<DashboardResponseDTO> response = controller.getDashboard();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(dashboard);
    }
}
