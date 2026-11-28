package com.example.AtlazDB.e2e;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.hasSize;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.restassured.path.json.JsonPath;

class DashboardApiIT extends AbstractE2ETest {

    private static final String SCHEMA = "schemas/dashboard.json";
    private static final String METRICS = "data.metrics.";
    private static final String ACTIVITIES = "data.todayActivities";
    private static final double TOLERANCE = 0.001;

    private static String todayAtNoon() {
        // the database runs in UTC, so "today" is computed in UTC as well
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.DAYS).plusHours(12).toString();
    }

    private static JsonPath dashboard() {
        return api().when().get(DASHBOARD)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA))
                .extract().jsonPath();
    }

    // ------------------------------------------------------------------ main flow

    @Test
    void shouldReportTheMetricsAndTheActivitiesOfToday() {
        long userId = createTechnician();
        long vehicleId = createVehicle(createModel(), "US01");
        long idleVehicleId = createVehicle(createModel(), "US02");
        assertThat(idleVehicleId).isNotEqualTo(vehicleId);

        Map<String, Object> order = orderBody(userId, vehicleId);
        order.put("departureDate", todayAtNoon());
        long orderId = api().body(order).when().post(SERVICE_ORDERS)
                .then().statusCode(200).extract().jsonPath().getLong("id");
        Map<String, Object> refueling = refuelingBody(userId, vehicleId, createCity());
        refueling.put("dateTime", todayAtNoon());
        api().body(refueling).when().post(REFUELINGS).then().statusCode(200);

        JsonPath json = dashboard();

        assertThat(json.getInt(METRICS + "activeVehicles")).isEqualTo(1);
        assertThat(json.getInt(METRICS + "totalVehicles")).isEqualTo(1);
        assertThat(json.getInt(METRICS + "techniciansInField")).isEqualTo(1);
        assertThat(json.getDouble(METRICS + "averageConsum")).isCloseTo(0.0, within(TOLERANCE));
        assertThat(json.getDouble(METRICS + "todayExpense")).isCloseTo(0.0, within(TOLERANCE));

        List<Map<String, Object>> activities = json.getList(ACTIVITIES);
        assertThat(activities).hasSize(2);
        Map<String, Object> displacement = activities.get(0);
        assertThat(displacement)
                .containsEntry("type", "DESLOCAMENTO")
                .containsEntry("vehiclePrefix", "US01")
                .containsEntry("technicianName", "User T001")
                .containsEntry("description", "Taubaté")
                .containsEntry("status", "EM ANDAMENTO")
                .containsEntry("statusColor", "AMBER");
        assertThat(((Number) displacement.get("id")).longValue()).isEqualTo(orderId);
        assertThat(activities.get(1))
                .containsEntry("type", "ABASTECIMENTO")
                .containsEntry("vehiclePrefix", "US01")
                .containsEntry("status", "CONCLUÍDO")
                .containsEntry("statusColor", "EMERALD");
    }

    // ------------------------------------------------------------------ alternative flows

    @Test
    void shouldReportEmptyMetricsWithoutData() {
        JsonPath json = dashboard();

        assertThat(json.getInt(METRICS + "activeVehicles")).isZero();
        assertThat(json.getInt(METRICS + "totalVehicles")).isZero();
        assertThat(json.getInt(METRICS + "techniciansInField")).isZero();
        assertThat(json.getDouble(METRICS + "averageConsum")).isCloseTo(0.0, within(TOLERANCE));
        api().when().get(DASHBOARD)
                .then().statusCode(200)
                .body(ACTIVITIES, hasSize(0))
                .body("data.vehicleKm", hasSize(0));
    }

    @Test
    void shouldShowACompletedServiceOrderAsDone() {
        long userId = createTechnician();
        long vehicleId = createVehicle(createModel(), "US01");
        Map<String, Object> open = orderBody(userId, vehicleId);
        open.put("departureDate", todayAtNoon());
        long orderId = api().body(open).when().post(SERVICE_ORDERS)
                .then().statusCode(200).extract().jsonPath().getLong("id");
        Map<String, Object> closing = completedOrderBody(userId, vehicleId, 150);
        closing.put("departureDate", todayAtNoon());
        closing.put("returnDate", todayAtNoon());
        api().body(closing).when().put(SERVICE_ORDERS + BY_ID, orderId).then().statusCode(200);

        JsonPath json = dashboard();

        assertThat(json.getString(ACTIVITIES + "[0].status")).isEqualTo("CONCLUÍDO");
        assertThat(json.getString(ACTIVITIES + "[0].statusColor")).isEqualTo("EMERALD");
        assertThat(json.getInt(METRICS + "activeVehicles")).isZero();
        assertThat(json.getInt(METRICS + "totalVehicles")).isEqualTo(1);
    }

    @Test
    void shouldNotListActivitiesOfOtherDays() {
        long userId = createTechnician();
        long vehicleId = createVehicle(createModel(), "US01");
        createCompletedOrder(userId, vehicleId, 150);
        createRefueling(userId, vehicleId, createCity(), null);

        api().when().get(DASHBOARD)
                .then().statusCode(200)
                .body(ACTIVITIES, hasSize(0));
    }

    @Test
    void shouldAverageTheConsumptionOfTheRefuelings() {
        long userId = createTechnician();
        long vehicleId = createVehicle(createModel(), "US01");
        long orderId = createCompletedOrder(userId, vehicleId, 500);
        createRefueling(userId, vehicleId, createCity(), orderId);

        assertThat(dashboard().getDouble(METRICS + "averageConsum")).isCloseTo(10.0, within(TOLERANCE));
    }

    // ------------------------------------------------------------------ exception flow

    @Test
    void shouldRejectUnsupportedMethods() {
        api().when().post(DASHBOARD).then().statusCode(405);
    }
}
