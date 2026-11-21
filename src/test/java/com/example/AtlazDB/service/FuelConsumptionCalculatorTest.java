package com.example.AtlazDB.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.support.TestData;

class FuelConsumptionCalculatorTest {

    private static Refueling refueling(BigDecimal departureKm, BigDecimal arrivalKm, BigDecimal liters) {
        ServiceOrder order = TestData.order(1L, null, null, departureKm, arrivalKm);
        return TestData.refueling(1L, order, liters);
    }

    @Test
    void shouldReturnZeroForEmptyList() {
        BigDecimal result = FuelConsumptionCalculator.averageKmPerLiter(List.of());

        assertThat(result).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldIgnoreRefuelingWithoutServiceOrder() {
        Refueling refueling = TestData.refueling(1L, null, BigDecimal.TEN);

        assertThat(FuelConsumptionCalculator.averageKmPerLiter(List.of(refueling)))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldIgnoreServiceOrderWithoutArrivalKm() {
        Refueling refueling = refueling(new BigDecimal("100"), null, BigDecimal.TEN);

        assertThat(FuelConsumptionCalculator.averageKmPerLiter(List.of(refueling)))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldIgnoreServiceOrderWithoutDepartureKm() {
        Refueling refueling = refueling(null, new BigDecimal("200"), BigDecimal.TEN);

        assertThat(FuelConsumptionCalculator.averageKmPerLiter(List.of(refueling)))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldIgnoreRefuelingWithoutLiters() {
        Refueling refueling = refueling(new BigDecimal("100"), new BigDecimal("200"), null);

        assertThat(FuelConsumptionCalculator.averageKmPerLiter(List.of(refueling)))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldIgnoreRefuelingWithZeroLiters() {
        Refueling refueling = refueling(new BigDecimal("100"), new BigDecimal("200"), BigDecimal.ZERO);

        assertThat(FuelConsumptionCalculator.averageKmPerLiter(List.of(refueling)))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldIgnoreTripsWithoutPositiveDistance() {
        Refueling refueling = refueling(new BigDecimal("200"), new BigDecimal("100"), BigDecimal.TEN);

        assertThat(FuelConsumptionCalculator.averageKmPerLiter(List.of(refueling)))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldAverageOnlyTheValidRefuelings() {
        Refueling first = refueling(new BigDecimal("100"), new BigDecimal("200"), BigDecimal.TEN);
        Refueling second = refueling(BigDecimal.ZERO, new BigDecimal("150"), BigDecimal.TEN);
        Refueling invalid = refueling(new BigDecimal("100"), null, BigDecimal.TEN);

        BigDecimal result = FuelConsumptionCalculator.averageKmPerLiter(List.of(first, second, invalid));

        assertThat(result).isEqualByComparingTo(new BigDecimal("12.5"));
    }

    @Test
    void shouldRoundToOneDecimalPlace() {
        Refueling refueling = refueling(BigDecimal.ZERO, new BigDecimal("100"), new BigDecimal("30"));

        BigDecimal result = FuelConsumptionCalculator.averageKmPerLiter(List.of(refueling));

        assertThat(result).isEqualByComparingTo(new BigDecimal("3.3"));
        assertThat(result.scale()).isEqualTo(1);
    }
}
