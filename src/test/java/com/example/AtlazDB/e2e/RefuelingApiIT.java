package com.example.AtlazDB.e2e;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

class RefuelingApiIT extends AbstractE2ETest {

    private static final String REFUELING_NOT_FOUND = "Refueling not found.";
    private static final String CURRENT_KM = "currentKm";
    private static final String SERVICE_ORDER_ID = "serviceOrderId";
    private static final String RECEIPT_NUMBER = "receiptNumber";
    private static final String SCHEMA = "schemas/";
    private static final String BY_MONTH = REFUELINGS + "/by-month";
    private static final String COUNT_BY_DATE = REFUELINGS + "/count-by-date";
    private static final String MONTH = "month";
    private static final String YEAR = "year";
    private static final String START_DATE = "startDate";
    private static final String END_DATE = "endDate";
    private static final double TOLERANCE = 0.001;

    private long userId;
    private long vehicleId;
    private long cityId;

    private void prepare() {
        userId = createTechnician();
        vehicleId = createVehicle(createModel(), "US01");
        cityId = createCity();
    }

    // ------------------------------------------------------------------ main flows

    @Test
    void shouldCreateARefuelingWithoutServiceOrder() {
        prepare();

        api().body(refuelingBody(userId, vehicleId, cityId))
                .when().post(REFUELINGS)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_REFUELING))
                .body(RECEIPT_NUMBER, equalTo("NF-100"))
                .body(CURRENT_KM, nullValue())
                .body("serviceOrder", nullValue())
                .body("user.id", equalTo((int) userId))
                .body("vehicle.id", equalTo((int) vehicleId))
                .body("city.id", equalTo((int) cityId));
    }

    @Test
    void shouldCreateARefuelingBoundToAServiceOrderAndTakeTheCurrentKmFromIt() {
        prepare();
        long orderId = createCompletedOrder(userId, vehicleId, 300);
        Map<String, Object> body = refuelingBody(userId, vehicleId, cityId);
        body.put(SERVICE_ORDER_ID, orderId);

        JsonPath json = api().body(body)
                .when().post(REFUELINGS)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_REFUELING))
                .body("serviceOrder.id", equalTo((int) orderId))
                .extract().jsonPath();

        assertThat(json.getDouble(CURRENT_KM)).isCloseTo(300.0, within(TOLERANCE));
        assertThat(json.getDouble("liters")).isCloseTo(40.0, within(TOLERANCE));
        assertThat(json.getDouble("totalValue")).isCloseTo(240.0, within(TOLERANCE));
    }

    @Test
    void shouldFindARefuelingById() {
        prepare();
        long id = createRefueling(userId, vehicleId, cityId, null);

        api().when().get(REFUELINGS + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_REFUELING))
                .body("id", equalTo((int) id));
    }

    @Test
    void shouldListTheRefuelings() {
        prepare();
        createRefueling(userId, vehicleId, cityId, null);
        createRefueling(userId, vehicleId, cityId, null);

        Response response = api().when().get(REFUELINGS)
                .then().statusCode(200).body("$", hasSize(2))
                .extract().response();

        assertEachMatchesSchema(response, SCHEMA_REFUELING);
    }

    @Test
    void shouldUpdateARefueling() {
        prepare();
        long id = createRefueling(userId, vehicleId, cityId, null);
        Map<String, Object> body = refuelingBody(userId, vehicleId, cityId);
        body.put(RECEIPT_NUMBER, "NF-200");
        body.put("liters", 50);

        JsonPath json = api().body(body)
                .when().put(REFUELINGS + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_REFUELING))
                .body(RECEIPT_NUMBER, equalTo("NF-200"))
                .extract().jsonPath();

        assertThat(json.getDouble("liters")).isCloseTo(50.0, within(TOLERANCE));
    }

    @Test
    void shouldDeleteARefueling() {
        prepare();
        long id = createRefueling(userId, vehicleId, cityId, null);

        api().when().delete(REFUELINGS + BY_ID, id).then().statusCode(200);

        assertError(api().when().get(REFUELINGS + BY_ID, id).then().extract().response(), 404, REFUELING_NOT_FOUND);
    }

    @Test
    void shouldFindTheRefuelingsOfAMonthAndCountThemByDate() {
        prepare();
        createRefueling(userId, vehicleId, cityId, null);

        Response inMonth = api().queryParam(MONTH, 4).queryParam(YEAR, 2026)
                .when().get(BY_MONTH)
                .then().statusCode(200).body("$", hasSize(1))
                .extract().response();
        api().queryParam(MONTH, 5).queryParam(YEAR, 2026)
                .when().get(BY_MONTH)
                .then().statusCode(200).body("$", hasSize(0));
        api().queryParam(START_DATE, "2026-04-01").queryParam(END_DATE, "2026-04-30")
                .when().get(COUNT_BY_DATE)
                .then().statusCode(200).body(equalTo("1"));
        api().queryParam(START_DATE, "2026-05-01").queryParam(END_DATE, "2026-05-31")
                .when().get(COUNT_BY_DATE)
                .then().statusCode(200).body(equalTo("0"));

        assertEachMatchesSchema(inMonth, SCHEMA_REFUELING);
    }

    @Test
    void shouldCalculateTheAverageConsumptionOfTheVehicle() {
        prepare();
        long orderId = createCompletedOrder(userId, vehicleId, 500);
        createRefueling(userId, vehicleId, cityId, orderId);

        // (500 - 100) km driven with 40 liters
        Double average = api().when().get(VEHICLES + BY_ID + "/average-consumption", vehicleId)
                .then().statusCode(200)
                .extract().as(Double.class);

        assertThat(average).isCloseTo(10.0, within(TOLERANCE));
    }

    // ------------------------------------------------------------------ alternative flows: filters

    @Test
    void shouldFilterByFuelType() {
        prepare();
        createRefueling(userId, vehicleId, cityId, null);

        api().queryParam("fuelType", "GASOLINA")
                .when().get(REFUELINGS)
                .then().statusCode(200).body("$", hasSize(0));
    }

    @Test
    void shouldFilterByTotalValue() {
        prepare();
        createRefueling(userId, vehicleId, cityId, null);

        api().queryParam("totalValue", 100)
                .when().get(REFUELINGS)
                .then().statusCode(200).body("$", hasSize(1));
        api().queryParam("totalValue", 240)
                .when().get(REFUELINGS)
                .then().statusCode(200).body("$", hasSize(0));
    }

    @Test
    void shouldFilterByCurrentKm() {
        prepare();
        long orderId = createCompletedOrder(userId, vehicleId, 300);
        createRefueling(userId, vehicleId, cityId, orderId);
        createRefueling(userId, vehicleId, cityId, null);

        api().queryParam(CURRENT_KM, 200)
                .when().get(REFUELINGS)
                .then().statusCode(200).body("$", hasSize(1));
    }

    @Test
    void shouldReturnAnEmptyListWithoutRefuelings() {
        api().when().get(REFUELINGS).then().statusCode(200).body("$", hasSize(0));
    }

    // ------------------------------------------------------------------ exception flows

    @Test
    void shouldReturnNotFoundForAMissingRefueling() {
        assertError(api().when().get(REFUELINGS + BY_ID, MISSING_ID).then().extract().response(),
                404, REFUELING_NOT_FOUND);
    }

    @Test
    void shouldNotUpdateAMissingRefueling() {
        prepare();

        Response response = api().body(refuelingBody(userId, vehicleId, cityId))
                .when().put(REFUELINGS + BY_ID, MISSING_ID)
                .then().extract().response();

        assertError(response, 404, REFUELING_NOT_FOUND);
    }

    @Test
    void shouldNotCreateARefuelingForAMissingUser() {
        prepare();

        Response response = api().body(refuelingBody(MISSING_ID, vehicleId, cityId))
                .when().post(REFUELINGS)
                .then().extract().response();

        assertError(response, 404, "User not found.");
    }

    @Test
    void shouldNotCreateARefuelingForAMissingVehicle() {
        prepare();

        Response response = api().body(refuelingBody(userId, MISSING_ID, cityId))
                .when().post(REFUELINGS)
                .then().extract().response();

        assertError(response, 404, "Vehicle not found.");
    }

    @Test
    void shouldNotCreateARefuelingForAMissingCity() {
        prepare();

        Response response = api().body(refuelingBody(userId, vehicleId, MISSING_ID))
                .when().post(REFUELINGS)
                .then().extract().response();

        assertError(response, 404, "City not found.");
    }

    @Test
    void shouldNotCreateARefuelingForAMissingServiceOrder() {
        prepare();
        Map<String, Object> body = refuelingBody(userId, vehicleId, cityId);
        body.put(SERVICE_ORDER_ID, MISSING_ID);

        Response response = api().body(body).when().post(REFUELINGS).then().extract().response();

        assertError(response, 404, "Service order not found.");
    }

    @Test
    void shouldRejectARefuelingWithoutTheRelatedIds() {
        prepare();
        Map<String, Object> body = refuelingBody(userId, vehicleId, cityId);
        body.remove("userId");

        Response response = api().body(body).when().post(REFUELINGS).then().extract().response();

        assertError(response, 400, "Invalid request data");
    }

    @Test
    void shouldRejectARefuelingWithoutLiters() {
        prepare();
        Map<String, Object> body = refuelingBody(userId, vehicleId, cityId);
        body.put("liters", null);

        Response response = api().body(body).when().post(REFUELINGS).then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldRejectInvalidQueryParameters() {
        api().queryParam("fuelType", "WATER").when().get(REFUELINGS).then().statusCode(400);
        api().queryParam(MONTH, 13).queryParam(YEAR, 2026).when().get(BY_MONTH).then().statusCode(400);
        api().queryParam(MONTH, 4).when().get(BY_MONTH).then().statusCode(400);
        api().queryParam(START_DATE, "not-a-date").queryParam(END_DATE, "2026-04-30")
                .when().get(COUNT_BY_DATE)
                .then().statusCode(400);
    }
}
