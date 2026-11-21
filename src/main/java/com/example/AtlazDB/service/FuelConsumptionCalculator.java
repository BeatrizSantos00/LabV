package com.example.AtlazDB.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;

/**
 * Computes the average fuel consumption (km per liter) of a set of refuelings.
 */
public final class FuelConsumptionCalculator {

    private FuelConsumptionCalculator() {
    }

    /**
     * Average km/liter rounded to one decimal place. Refuelings without a complete service order
     * (departure and arrival km) or without a positive amount of liters are ignored.
     * Returns zero when no refueling can be used.
     */
    public static BigDecimal averageKmPerLiter(List<Refueling> refuelings) {
        double sum = 0;
        int count = 0;

        for (Refueling refueling : refuelings) {
            double consumption = consumptionOf(refueling);
            if (consumption > 0) {
                sum += consumption;
                count++;
            }
        }

        if (count == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(sum / count).setScale(1, RoundingMode.HALF_UP);
    }

    private static double consumptionOf(Refueling refueling) {
        ServiceOrder order = refueling.getServiceOrder();
        BigDecimal liters = refueling.getLiters();

        if (order == null
                || order.getArrivalKm() == null
                || order.getDepartureKm() == null
                || liters == null
                || liters.signum() <= 0) {
            return 0;
        }

        double km = order.getArrivalKm().doubleValue() - order.getDepartureKm().doubleValue();
        return km / liters.doubleValue();
    }
}
