package com.example.AtlazDB.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.AtlazDB.model.Refueling;
import com.example.AtlazDB.model.ServiceOrder;
import com.example.AtlazDB.model.Vehicle;

@Service
public class GenerateCsv {

    private static final String HEADER =
            "vehicle,service_type,justification,requester,destination,departure_km,arrival_km,"
                    + "departure_date,return_date,liters,total_value,receipt\n";

    public byte[] generateCSV(List<ServiceOrder> orders, List<Refueling> refuelings) {
        StringBuilder csv = new StringBuilder(HEADER);

        for (ServiceOrder order : orders) {
            Optional<Refueling> refueling = refuelings.stream()
                    .filter(candidate -> candidate.getServiceOrder() != null
                            && Objects.equals(candidate.getServiceOrder().getId(), order.getId()))
                    .findFirst();

            appendRow(csv,
                    order.getVehicle().getPrefix(),
                    order.getServiceType(),
                    order.getJustification(),
                    order.getRequester(),
                    order.getDestinationLocation(),
                    order.getDepartureKm(),
                    order.getArrivalKm(),
                    order.getDepartureDate(),
                    order.getReturnDate(),
                    refueling.map(Refueling::getLiters).orElse(null),
                    refueling.map(Refueling::getTotalValue).orElse(null),
                    refueling.map(Refueling::getReceiptNumber).orElse(null));
        }

        refuelings.stream()
                .filter(refueling -> refueling.getServiceOrder() == null)
                .forEach(refueling -> appendRow(csv,
                        Optional.ofNullable(refueling.getVehicle()).map(Vehicle::getPrefix).orElse(null),
                        "ABASTECIMENTO",
                        null, null, null, null, null,
                        refueling.getDateTime(),
                        null,
                        refueling.getLiters(),
                        refueling.getTotalValue(),
                        refueling.getReceiptNumber()));

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private static void appendRow(StringBuilder csv, Object... fields) {
        for (int i = 0; i < fields.length; i++) {
            csv.append(escape(fields[i]));
            csv.append(i < fields.length - 1 ? "," : "\n");
        }
    }
}
