package com.example.AtlazDB.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.AtlazDB.enums.VehicleStatus;
import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.model.Vehicle;
import com.example.AtlazDB.support.TestData;

class GenerateCsvTest {

    private static final String HEADER =
            "vehicle,service_type,justification,requester,destination,departure_km,arrival_km,"
                    + "departure_date,return_date,liters,total_value,receipt\n";
    private static final String PREFIX = "US01";
    private static final String TYPE = "ADMINISTRATIVO";
    private static final String DESTINATION = "Taubaté";
    private static final String DEPARTURE_DATE = "2026-04-02T17:36:17";
    private static final String RETURN_DATE = "2026-04-02T18:36:17";
    private static final String EMPTY = "";

    private final GenerateCsv generateCsv = new GenerateCsv();

    private static ServiceOrder order(Long id) {
        Vehicle vehicle = TestData.vehicle(1L, PREFIX, VehicleStatus.DISPONIVEL, CnhType.B);
        ServiceOrder order = TestData.order(id, vehicle, null, new BigDecimal("100"), null);
        order.setRequester(EMPTY);
        order.setDepartureDate(LocalDateTime.parse(DEPARTURE_DATE));
        return order;
    }

    private String csv(List<ServiceOrder> orders, List<Refueling> refuelings) {
        return new String(generateCsv.generateCSV(orders, refuelings), StandardCharsets.UTF_8);
    }

    private static String row(String... fields) {
        return String.join(",", fields) + "\n";
    }

    @Test
    void shouldGenerateOnlyTheHeaderWhenThereAreNoRecords() {
        assertThat(csv(List.of(), List.of())).isEqualTo(HEADER);
    }

    @Test
    void shouldJoinTheOrderWithItsRefueling() {
        ServiceOrder order = order(1L);
        order.setJustification("Visit");
        order.setRequester("Ana");
        order.setArrivalKm(new BigDecimal("150"));
        order.setReturnDate(LocalDateTime.parse(RETURN_DATE));
        Refueling refueling = TestData.refueling(7L, order, BigDecimal.TEN);

        String result = csv(List.of(order), List.of(refueling));

        assertThat(result).isEqualTo(HEADER
                + row(PREFIX, TYPE, "Visit", "Ana", DESTINATION, "100", "150",
                        DEPARTURE_DATE, RETURN_DATE, "10", "50", "NF-7"));
    }

    @Test
    void shouldWriteEmptyColumnsWhenTheOrderHasNoRefueling() {
        ServiceOrder order = order(1L);
        Refueling withoutOrder = TestData.refueling(8L, null, BigDecimal.ONE);
        Refueling otherOrder = TestData.refueling(9L, order(99L), BigDecimal.ONE);

        String result = csv(List.of(order), List.of(withoutOrder, otherOrder));

        String orderRow = row(PREFIX, TYPE, EMPTY, EMPTY, DESTINATION, "100", EMPTY,
                DEPARTURE_DATE, EMPTY, EMPTY, EMPTY, EMPTY);
        String refuelingRow = row(EMPTY, "ABASTECIMENTO", EMPTY, EMPTY, EMPTY, EMPTY, EMPTY,
                EMPTY, EMPTY, "1", "50", "NF-8");
        assertThat(result).isEqualTo(HEADER + orderRow + refuelingRow);
    }

    @Test
    void shouldWriteRefuelingsWithoutOrderUsingTheVehiclePrefix() {
        Refueling refueling = TestData.refueling(8L, null, BigDecimal.ONE);
        refueling.setVehicle(TestData.vehicle(2L, "US02", VehicleStatus.DISPONIVEL, CnhType.B));
        refueling.setDateTime(LocalDateTime.parse(DEPARTURE_DATE));

        String result = csv(List.of(), List.of(refueling));

        assertThat(result).isEqualTo(HEADER
                + row("US02", "ABASTECIMENTO", EMPTY, EMPTY, EMPTY, EMPTY, EMPTY,
                        DEPARTURE_DATE, EMPTY, "1", "50", "NF-8"));
    }

    @Test
    void shouldEscapeCommasQuotesAndLineBreaks() {
        ServiceOrder order = order(1L);
        order.setJustification("A, B");
        order.setRequester("He said \"hi\"");
        order.setDestinationLocation("L1\nL2");

        String result = csv(List.of(order), List.of());

        assertThat(result)
                .contains("\"A, B\"")
                .contains("\"He said \"\"hi\"\"\"")
                .contains("\"L1\nL2\"");
    }
}
