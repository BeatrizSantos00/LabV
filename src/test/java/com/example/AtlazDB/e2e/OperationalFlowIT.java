package com.example.AtlazDB.e2e;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.restassured.path.json.JsonPath;

/**
 * Walks through the whole business flow with the REST API only: login, trip, refueling,
 * trip closing, consumption, and the rules that block deleting or deactivating records in use.
 */
class OperationalFlowIT extends AbstractE2ETest {

    private static final String STATUS = "status";
    private static final String USER_STATUS = "userStatus";
    private static final double TOLERANCE = 0.001;

    @Test
    void shouldRunACompleteTripFromLoginToConsumption() {
        // a technician registers and authenticates
        long userId = createTechnician();
        api().body(Map.of("email", "technician@atlaz.com", "password", "secret-T001"))
                .when().post(AUTH_LOGIN)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/login-response.json"));

        // the vehicle is available for this technician
        long modelId = createModel();
        long vehicleId = createVehicle(modelId, "US01");
        api().when().get(VEHICLES + "/available/{userId}", userId)
                .then().statusCode(200).body("$", hasSize(1));

        // the trip starts: user and vehicle are busy and the vehicle is no longer offered
        long orderId = createOpenOrder(userId, vehicleId);
        assertThat(statusOf(VEHICLES, vehicleId, STATUS)).isEqualTo("EM_USO");
        assertThat(statusOf(USERS, userId, USER_STATUS)).isEqualTo("EM_CAMPO");
        api().when().get(VEHICLES + "/available/{userId}", userId)
                .then().statusCode(200).body("$", hasSize(0));

        // the user cannot be deactivated nor the vehicle deleted during the trip
        Map<String, Object> deactivation = userBody("technician@atlaz.com", "T001", "TECNICO", List.of("B"));
        deactivation.put(USER_STATUS, "DESLIGADO");
        assertError(api().body(deactivation).when().put(USERS + BY_ID, userId).then().extract().response(),
                422, "Ordem de Serviço em andamento");
        api().when().delete(VEHICLES + BY_ID, vehicleId).then().statusCode(409);

        // refueling during the trip and trip closing
        long cityId = createCity();
        api().body(completedOrderBody(userId, vehicleId, 500))
                .when().put(SERVICE_ORDERS + BY_ID, orderId)
                .then().statusCode(200);
        long refuelingId = createRefueling(userId, vehicleId, cityId, orderId);

        // everything is released and the consumption is available
        assertThat(statusOf(VEHICLES, vehicleId, STATUS)).isEqualTo("DISPONIVEL");
        assertThat(statusOf(USERS, userId, USER_STATUS)).isEqualTo("DISPONIVEL");
        JsonPath refueling = api().when().get(REFUELINGS + BY_ID, refuelingId)
                .then().statusCode(200).body(matchesJsonSchemaInClasspath("schemas/refueling.json"))
                .extract().jsonPath();
        assertThat(refueling.getDouble("currentKm")).isCloseTo(500.0, within(TOLERANCE));
        Double average = api().when().get(VEHICLES + BY_ID + "/average-consumption", vehicleId)
                .then().statusCode(200).extract().as(Double.class);
        assertThat(average).isCloseTo(10.0, within(TOLERANCE));
        api().when().get(SERVICE_ORDERS + "/user/{userId}", userId)
                .then().statusCode(200).body("$", hasSize(1));

        // the vehicle can finally be retired, but still cannot be deleted because of its history
        Map<String, Object> retirement = vehicleBody(modelId, "US01");
        retirement.put(STATUS, "DESATIVADA");
        api().body(retirement).when().put(VEHICLES + BY_ID, vehicleId)
                .then().statusCode(200).body(STATUS, equalTo("DESATIVADA"));
        api().when().delete(VEHICLES + BY_ID, vehicleId).then().statusCode(409);
    }

    @Test
    void shouldKeepTheRefuelingWhenItsServiceOrderIsDeletedAndThenDeleteTheOtherRecords() {
        long userId = createTechnician();
        long modelId = createModel();
        long vehicleId = createVehicle(modelId, "US01");
        long cityId = createCity();
        long orderId = createCompletedOrder(userId, vehicleId, 300);
        long refuelingId = createRefueling(userId, vehicleId, cityId, orderId);

        // the refueling only references the service order, so it survives without it
        api().when().delete(SERVICE_ORDERS + BY_ID, orderId).then().statusCode(200);
        api().when().get(REFUELINGS + BY_ID, refuelingId)
                .then().statusCode(200)
                .body("serviceOrder", nullValue());

        // the remaining records are removed from the leaves to the roots
        api().when().delete(REFUELINGS + BY_ID, refuelingId).then().statusCode(200);
        api().when().delete(VEHICLES + BY_ID, vehicleId).then().statusCode(204);
        api().when().delete(MODELS + BY_ID, modelId).then().statusCode(200);
        api().when().delete(CITIES + BY_ID, cityId).then().statusCode(200);
        api().when().delete(USERS + BY_ID, userId).then().statusCode(200);
    }

    private static String statusOf(String path, long id, String field) {
        return api().when().get(path + BY_ID, id).then().statusCode(200).extract().jsonPath().getString(field);
    }
}
