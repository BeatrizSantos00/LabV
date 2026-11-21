package com.example.AtlazDB.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.example.AtlazDB.dto.VehicleRequestDTO;
import com.example.AtlazDB.dto.VehicleResponseDTO;
import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.service.VehicleService;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class VehicleControllerTest {

    @Mock
    private VehicleService service;

    @InjectMocks
    private VehicleController controller;

    private static VehicleResponseDTO response() {
        return new VehicleResponseDTO(TestData.vehicle(1L, "US01", VehicleStatus.DISPONIVEL, CnhType.B));
    }

    @Test
    void shouldListVehicles() {
        VehicleResponseDTO vehicle = response();
        when(service.listAll()).thenReturn(List.of(vehicle));

        ResponseEntity<List<VehicleResponseDTO>> result = controller.list();

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).containsExactly(vehicle);
    }

    @Test
    void shouldFindVehicleById() {
        VehicleResponseDTO vehicle = response();
        when(service.findById(1L)).thenReturn(vehicle);

        assertThat(controller.findById(1L).getBody()).isSameAs(vehicle);
    }

    @Test
    void shouldListAvailableVehiclesOfAUser() {
        VehicleResponseDTO vehicle = response();
        when(service.findAvailableVehiclesByUser(5L)).thenReturn(List.of(vehicle));

        assertThat(controller.listAvailableVehicles(5L)).containsExactly(vehicle);
    }

    @Test
    void shouldCreateVehicle() {
        VehicleResponseDTO vehicle = response();
        VehicleRequestDTO dto = new VehicleRequestDTO();
        when(service.save(dto)).thenReturn(vehicle);

        assertThat(controller.create(dto).getBody()).isSameAs(vehicle);
    }

    @Test
    void shouldUpdateVehicle() {
        VehicleResponseDTO vehicle = response();
        VehicleRequestDTO dto = new VehicleRequestDTO();
        when(service.update(1L, dto)).thenReturn(vehicle);

        assertThat(controller.update(1L, dto).getBody()).isSameAs(vehicle);
    }

    @Test
    void shouldDeleteVehicleWithNoContent() {
        ResponseEntity<Void> result = controller.delete(1L);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(service).delete(1L);
    }

    @Test
    void shouldListVehicleStatuses() {
        assertThat(controller.getVehicleStatuses().getBody()).containsExactly(VehicleStatus.values());
    }

    @Test
    void shouldReturnTheAverageConsumption() {
        when(service.calculateAverageConsumption(1L)).thenReturn(11.5);

        assertThat(controller.getAverageConsumption(1L).getBody()).isEqualTo(11.5);
    }

    @Test
    void shouldUpdateTheOilChangeKm() {
        VehicleResponseDTO vehicle = response();
        BigDecimal km = new BigDecimal("30000");
        when(service.atualizarKmTrocaOleo(1L, km)).thenReturn(vehicle);

        assertThat(controller.atualizarKmTrocaOleo(1L, km).getBody()).isSameAs(vehicle);
    }
}
