package com.example.AtlazDB.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.example.AtlazDB.dto.ServiceOrderRequestDTO;
import com.example.AtlazDB.enums.OccurrenceType;
import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.service.GenerateCsv;
import com.example.AtlazDB.service.RefuelingService;
import com.example.AtlazDB.service.ServiceOrderService;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class ServiceOrderControllerTest {

    private static final LocalDate START = LocalDate.of(2026, 4, 1);
    private static final LocalDate END = LocalDate.of(2026, 4, 30);
    private static final byte[] CSV = "csv-content".getBytes(StandardCharsets.UTF_8);

    @Mock
    private ServiceOrderService service;

    @Mock
    private RefuelingService refuelingService;

    @Mock
    private GenerateCsv generateCsv;

    @InjectMocks
    private ServiceOrderController controller;

    private final ServiceOrder order = TestData.order(1L, null, null, BigDecimal.ZERO, null);
    private final Refueling refueling = TestData.refueling(1L, order, BigDecimal.TEN);

    private void stubEverything() {
        when(service.listAll()).thenReturn(List.of(order));
        when(refuelingService.listAll()).thenReturn(List.of(refueling));
    }

    @Test
    void shouldListServiceOrders() {
        when(service.listAll()).thenReturn(List.of(order));

        assertThat(controller.list()).containsExactly(order);
    }

    @Test
    void shouldListOccurrenceTypes() {
        assertThat(controller.listTypes()).containsExactly(OccurrenceType.values());
    }

    @Test
    void shouldFindServiceOrderById() {
        when(service.findById(1L)).thenReturn(order);

        assertThat(controller.findById(1L)).isSameAs(order);
    }

    @Test
    void shouldFindServiceOrdersOfAUser() {
        when(service.findByUserId(5L)).thenReturn(List.of(order));

        assertThat(controller.findByUserId(5L).getBody()).containsExactly(order);
    }

    @Test
    void shouldCreateServiceOrder() {
        ServiceOrderRequestDTO dto = new ServiceOrderRequestDTO();
        when(service.save(dto)).thenReturn(order);

        assertThat(controller.create(dto)).isSameAs(order);
    }

    @Test
    void shouldUpdateServiceOrder() {
        ServiceOrderRequestDTO dto = new ServiceOrderRequestDTO();
        when(service.update(1L, dto)).thenReturn(order);

        assertThat(controller.update(1L, dto)).isSameAs(order);
    }

    @Test
    void shouldDeleteServiceOrder() {
        controller.delete(1L);

        verify(service).delete(1L);
    }

    @Test
    void shouldFindServiceOrdersByMonth() {
        when(service.findByMonthAndYear(4, 2026)).thenReturn(List.of(order));

        assertThat(controller.findByMonth(4, 2026).getBody()).containsExactly(order);
    }

    @Test
    void shouldCountServiceOrdersByInterval() {
        when(service.countServiceOrdersByDateInterval(START, END)).thenReturn(8L);

        assertThat(controller.countByInterval(START, END).getBody()).isEqualTo(8L);
    }

    @Test
    void shouldDownloadTheCsvOfEverythingWithoutFilters() {
        stubEverything();
        when(generateCsv.generateCSV(List.of(order), List.of(refueling))).thenReturn(CSV);

        ResponseEntity<byte[]> response = controller.downloadCSV(null, null, null, null, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(CSV);
        assertThat(response.getHeaders().getFirst("Content-Disposition")).isEqualTo("attachment; filename=records.csv");
        assertThat(response.getHeaders().getFirst("Content-Type")).isEqualTo("text/csv; charset=UTF-8");
    }

    @Test
    void shouldIgnoreAnIncompleteIntervalWhenDownloadingTheCsv() {
        stubEverything();
        when(generateCsv.generateCSV(List.of(order), List.of(refueling))).thenReturn(CSV);

        ResponseEntity<byte[]> response = controller.downloadCSV(START, null, null, null, null);

        assertThat(response.getBody()).isEqualTo(CSV);
    }

    @Test
    void shouldDownloadTheCsvOfAnInterval() {
        when(service.findByInterval(START, END)).thenReturn(List.of(order));
        when(refuelingService.findByInterval(START, END)).thenReturn(List.of(refueling));
        when(generateCsv.generateCSV(List.of(order), List.of(refueling))).thenReturn(CSV);

        ResponseEntity<byte[]> response = controller.downloadCSV(START, END, null, null, null);

        assertThat(response.getBody()).isEqualTo(CSV);
    }

    @Test
    void shouldIgnoreAnIncompleteMonthWhenDownloadingTheCsv() {
        stubEverything();
        when(generateCsv.generateCSV(List.of(order), List.of(refueling))).thenReturn(CSV);

        ResponseEntity<byte[]> response = controller.downloadCSV(null, null, 4, null, null);

        assertThat(response.getBody()).isEqualTo(CSV);
    }

    @Test
    void shouldDownloadTheCsvOfAMonth() {
        when(service.findByMonthAndYear(4, 2026)).thenReturn(List.of(order));
        when(refuelingService.findByMonthAndYear(4, 2026)).thenReturn(List.of(refueling));
        when(generateCsv.generateCSV(List.of(order), List.of(refueling))).thenReturn(CSV);

        ResponseEntity<byte[]> response = controller.downloadCSV(null, null, 4, 2026, null);

        assertThat(response.getBody()).isEqualTo(CSV);
    }

    @Test
    void shouldDownloadOnlyRefuelingsForTheRefuelingCategory() {
        stubEverything();
        when(generateCsv.generateCSV(List.of(), List.of(refueling))).thenReturn(CSV);

        ResponseEntity<byte[]> response = controller.downloadCSV(null, null, null, null, "abastecimento");

        assertThat(response.getBody()).isEqualTo(CSV);
    }

    @Test
    void shouldDownloadOnlyServiceOrdersForTheServiceOrderCategory() {
        stubEverything();
        when(generateCsv.generateCSV(List.of(order), List.of())).thenReturn(CSV);

        ResponseEntity<byte[]> response = controller.downloadCSV(null, null, null, null, "os");

        assertThat(response.getBody()).isEqualTo(CSV);
    }
}
