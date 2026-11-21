package com.example.AtlazDB.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.example.AtlazDB.dto.RefuelingRequestDTO;
import com.example.AtlazDB.enums.FuelType;
import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.service.RefuelingService;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class RefuelingControllerTest {

    @Mock
    private RefuelingService service;

    @InjectMocks
    private RefuelingController controller;

    private static Refueling refueling() {
        return TestData.refueling(1L, null, BigDecimal.TEN);
    }

    @Test
    void shouldSearchWithFilters() {
        Refueling refueling = refueling();
        when(service.searchWithFilters(FuelType.GNV, BigDecimal.ONE, BigDecimal.TEN))
                .thenReturn(List.of(refueling));

        assertThat(controller.search(FuelType.GNV, BigDecimal.ONE, BigDecimal.TEN)).containsExactly(refueling);
    }

    @Test
    void shouldFindRefuelingById() {
        Refueling refueling = refueling();
        when(service.findById(1L)).thenReturn(refueling);

        assertThat(controller.findById(1L)).isSameAs(refueling);
    }

    @Test
    void shouldCreateRefueling() {
        Refueling refueling = refueling();
        RefuelingRequestDTO dto = new RefuelingRequestDTO();
        when(service.save(dto)).thenReturn(refueling);

        assertThat(controller.create(dto)).isSameAs(refueling);
    }

    @Test
    void shouldUpdateRefueling() {
        Refueling refueling = refueling();
        RefuelingRequestDTO dto = new RefuelingRequestDTO();
        when(service.update(1L, dto)).thenReturn(refueling);

        assertThat(controller.update(1L, dto)).isSameAs(refueling);
    }

    @Test
    void shouldDeleteRefueling() {
        controller.delete(1L);

        verify(service).delete(1L);
    }

    @Test
    void shouldFindRefuelingsByMonth() {
        Refueling refueling = refueling();
        when(service.findByMonthAndYear(4, 2026)).thenReturn(List.of(refueling));

        ResponseEntity<List<Refueling>> response = controller.findByMonth(4, 2026);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(refueling);
    }

    @Test
    void shouldCountRefuelingsByDate() {
        LocalDate start = LocalDate.of(2026, 4, 1);
        LocalDate end = LocalDate.of(2026, 4, 30);
        when(service.countRefuelingsByDateInterval(start, end)).thenReturn(6L);

        assertThat(controller.countRefuelingsByDate(start, end).getBody()).isEqualTo(6L);
    }
}
