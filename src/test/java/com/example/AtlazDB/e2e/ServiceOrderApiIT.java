package com.example.AtlazDB.e2e;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

class ServiceOrderApiIT extends AbstractE2ETest {

    private static final String ORDER_NOT_FOUND = "Service order not found.";
    private static final String ARRIVAL_KM = "arrivalKm";
    private static final String RETURN_DATE_FIELD = "returnDate";
    private static final String SCHEMA = "schemas/";
    private static final String CSV_PATH = SERVICE_ORDERS + "/csv";
    private static final double TOLERANCE = 0.001;

    private long userId;
    private long vehicleId;

    private void prepareDriverAndVehicle() {
        userId = createTechnician();
        vehicleId = createVehicle(createModel(), "US01");
    }

    private JsonPath vehicle() {
        return api().when().get(VEHICLES + BY_ID, vehicleId).then().statusCode(200).extract().jsonPath();
    }

    private JsonPath user() {
        return api().when().get(USERS + BY_ID, userId).then().statusCode(200).extract().jsonPath();
    }

    // ------------------------------------------------------------------ main flows

    @Test
    void shouldCreateAnOpenServiceOrderAndPutTheUserAndVehicleInUse() {
        prepareDriverAndVehicle();

        api().body(orderBody(userId, vehicleId))
                .when().post(SERVICE_ORDERS)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_SERVICE_ORDER))
                .body("serviceType", equalTo("AUDITORIA"))
                .body("destinationLocation", equalTo("Taubaté"))
                .body("requester", equalTo("Requester"))
                .body(ARRIVAL_KM, nullValue())
                .body(RETURN_DATE_FIELD, nullValue())
                .body("user.id", equalTo((int) userId))
                .body("vehicle.id", equalTo((int) vehicleId));

        assertThat(vehicle().getString("status")).isEqualTo("EM_USO");
        assertThat(user().getString("userStatus")).isEqualTo("EM_CAMPO");
    }

    @Test
    void shouldCloseAServiceOrderReleasingTheUserAndTheVehicle() {
        prepareDriverAndVehicle();
        long orderId = createOpenOrder(userId, vehicleId);
        Map<String, Object> closing = completedOrderBody(userId, vehicleId, 300);

        JsonPath json = api().body(closing)
                .when().put(SERVICE_ORDERS + BY_ID, orderId)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_SERVICE_ORDER))
                .body(RETURN_DATE_FIELD, equalTo(RETURN_DATE))
                .extract().jsonPath();

        assertThat(json.getDouble(ARRIVAL_KM)).isCloseTo(300.0, within(TOLERANCE));
        JsonPath releasedVehicle = vehicle();
        assertThat(releasedVehicle.getString("status")).isEqualTo("DISPONIVEL");
        assertThat(releasedVehicle.getDouble("km")).isCloseTo(300.0, within(TOLERANCE));
        assertThat(user().getString("userStatus")).isEqualTo("DISPONIVEL");
    }

    @Test
    void shouldFindAServiceOrderById() {
        prepareDriverAndVehicle();
        long orderId = createOpenOrder(userId, vehicleId);

        api().when().get(SERVICE_ORDERS + BY_ID, orderId)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_SERVICE_ORDER))
                .body("id", equalTo((int) orderId));
    }

    @Test
    void shouldListTheServiceOrdersAndThoseOfAUser() {
        prepareDriverAndVehicle();
        createOpenOrder(userId, vehicleId);
        createOpenOrder(userId, vehicleId);

        Response all = api().when().get(SERVICE_ORDERS).then().statusCode(200).body("$", hasSize(2))
                .extract().response();
        Response ofUser = api().when().get(SERVICE_ORDERS + "/user/{userId}", userId)
                .then().statusCode(200).body("$", hasSize(2))
                .extract().response();

        assertEachMatchesSchema(all, SCHEMA_SERVICE_ORDER);
        assertEachMatchesSchema(ofUser, SCHEMA_SERVICE_ORDER);
    }

    @Test
    void shouldDeleteAServiceOrder() {
        prepareDriverAndVehicle();
        long orderId = createOpenOrder(userId, vehicleId);

        api().when().delete(SERVICE_ORDERS + BY_ID, orderId).then().statusCode(200);

        assertError(api().when().get(SERVICE_ORDERS + BY_ID, orderId).then().extract().response(), 404, ORDER_NOT_FOUND);
    }

    @Test
    void shouldListTheOccurrenceTypes() {
        api().when().get(SERVICE_ORDERS + "/occurrence-types")
                .then().statusCode(200)
                .body("$", hasSize(11))
                .body("[0]", equalTo("ADMINISTRATIVO"))
                .body("[10]", equalTo("VERIFICACAO"));
    }

    @Test
    void shouldFindTheServiceOrdersOfAMonthAndCountThemByInterval() {
        prepareDriverAndVehicle();
        createOpenOrder(userId, vehicleId);

        api().queryParam("month", 4).queryParam("year", 2026)
                .when().get(SERVICE_ORDERS + "/by-month")
                .then().statusCode(200).body("$", hasSize(1));
        api().queryParam("month", 5).queryParam("year", 2026)
                .when().get(SERVICE_ORDERS + "/by-month")
                .then().statusCode(200).body("$", hasSize(0));
        api().queryParam("dataInicio", "2026-04-01").queryParam("dataFim", "2026-04-30")
                .when().get(SERVICE_ORDERS + "/count-by-interval")
                .then().statusCode(200).body(equalTo("1"));
        api().queryParam("dataInicio", "2026-05-01").queryParam("dataFim", "2026-05-31")
                .when().get(SERVICE_ORDERS + "/count-by-interval")
                .then().statusCode(200).body(equalTo("0"));
    }

    @Test
    void shouldDownloadTheCsvOfTheRecords() {
        prepareDriverAndVehicle();
        long orderId = createCompletedOrder(userId, vehicleId, 150);
        createRefueling(userId, vehicleId, createCity(), orderId);

        Response response = api().when().get(CSV_PATH)
                .then().statusCode(200)
                .contentType(startsWith("text/csv"))
                .header("Content-Disposition", containsString("records.csv"))
                .extract().response();

        String[] lines = response.asString().split("\n");
        assertThat(lines[0]).startsWith("vehicle,service_type,justification");
        assertThat(lines).hasSize(2);
        assertThat(lines[1]).isEqualTo(
                "US01,AUDITORIA,Audit visit,Requester,Taubaté,100.00,150.00,"
                        + "2026-04-02T08:00,2026-04-02T18:00,40.00,240.00,NF-100");
    }

    // ------------------------------------------------------------------ alternative flows

    @Test
    void shouldCreateAServiceOrderAlreadyCompleted() {
        prepareDriverAndVehicle();

        JsonPath json = api().body(completedOrderBody(userId, vehicleId, 150))
                .when().post(SERVICE_ORDERS)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_SERVICE_ORDER))
                .extract().jsonPath();

        assertThat(json.getDouble(ARRIVAL_KM)).isCloseTo(150.0, within(TOLERANCE));
        assertThat(vehicle().getDouble("km")).isCloseTo(150.0, within(TOLERANCE));
    }

    @Test
    void shouldIgnoreTheArrivalKmWhenThereIsNoReturnDate() {
        prepareDriverAndVehicle();
        Map<String, Object> body = orderBody(userId, vehicleId);
        body.put(ARRIVAL_KM, 150);

        api().body(body)
                .when().post(SERVICE_ORDERS)
                .then().statusCode(200)
                .body(ARRIVAL_KM, nullValue());
    }

    @Test
    void shouldReleaseTheUserAndTheVehicleWhenTheUpdateHasNoArrivalData() {
        prepareDriverAndVehicle();
        long orderId = createOpenOrder(userId, vehicleId);

        api().body(orderBody(userId, vehicleId))
                .when().put(SERVICE_ORDERS + BY_ID, orderId)
                .then().statusCode(200)
                .body(ARRIVAL_KM, nullValue());

        assertThat(vehicle().getString("status")).isEqualTo("DISPONIVEL");
    }

    @Test
    void shouldExportOnlyTheRequestedCategoryAndInterval() {
        prepareDriverAndVehicle();
        long orderId = createCompletedOrder(userId, vehicleId, 150);
        createRefueling(userId, vehicleId, createCity(), null);
        assertThat(orderId).isPositive();

        String onlyRefuelings = api().queryParam("categoria", "abastecimento")
                .when().get(CSV_PATH).then().statusCode(200).extract().asString();
        String onlyOrders = api().queryParam("categoria", "os")
                .when().get(CSV_PATH).then().statusCode(200).extract().asString();
        String ofTheMonth = api().queryParam("month", 4).queryParam("year", 2026)
                .when().get(CSV_PATH).then().statusCode(200).extract().asString();
        String ofTheInterval = api().queryParam("dataInicio", "2026-04-01").queryParam("dataFim", "2026-04-30")
                .when().get(CSV_PATH).then().statusCode(200).extract().asString();
        String outsideTheInterval = api().queryParam("dataInicio", "2026-05-01").queryParam("dataFim", "2026-05-31")
                .when().get(CSV_PATH).then().statusCode(200).extract().asString();

        assertThat(onlyRefuelings).contains("ABASTECIMENTO").doesNotContain("AUDITORIA");
        assertThat(onlyOrders).contains("AUDITORIA").doesNotContain("ABASTECIMENTO");
        assertThat(ofTheMonth).contains("AUDITORIA").contains("ABASTECIMENTO");
        assertThat(ofTheInterval).contains("AUDITORIA").contains("ABASTECIMENTO");
        assertThat(outsideTheInterval.split("\n")).hasSize(1);
    }

    // ------------------------------------------------------------------ exception flows

    @Test
    void shouldReturnNotFoundForAMissingServiceOrder() {
        assertError(api().when().get(SERVICE_ORDERS + BY_ID, MISSING_ID).then().extract().response(),
                404, ORDER_NOT_FOUND);
    }

    @Test
    void shouldNotUpdateAMissingServiceOrder() {
        prepareDriverAndVehicle();

        Response response = api().body(completedOrderBody(userId, vehicleId, 300))
                .when().put(SERVICE_ORDERS + BY_ID, MISSING_ID)
                .then().extract().response();

        assertError(response, 404, ORDER_NOT_FOUND);
    }

    @Test
    void shouldNotCreateAServiceOrderForAMissingUser() {
        prepareDriverAndVehicle();

        Response response = api().body(orderBody(MISSING_ID, vehicleId))
                .when().post(SERVICE_ORDERS)
                .then().extract().response();

        assertError(response, 404, "User not found.");
    }

    @Test
    void shouldNotCreateAServiceOrderForAMissingVehicle() {
        prepareDriverAndVehicle();

        Response response = api().body(orderBody(userId, MISSING_ID))
                .when().post(SERVICE_ORDERS)
                .then().extract().response();

        assertError(response, 404, "Vehicle not found.");
    }

    @Test
    void shouldNotCreateAServiceOrderWithoutUser() {
        prepareDriverAndVehicle();
        Map<String, Object> body = orderBody(userId, vehicleId);
        body.remove("userId");

        Response response = api().body(body).when().post(SERVICE_ORDERS).then().extract().response();

        assertError(response, 400, "Invalid request data");
    }

    @Test
    void shouldNotCreateAServiceOrderWhenTheUserLacksTheRequiredCnh() {
        long driver = createUser("driver@atlaz.com", "D001", "TECNICO", "A");
        long car = createVehicle(createModel(), "US01");

        Response response = api().body(orderBody(driver, car))
                .when().post(SERVICE_ORDERS)
                .then().extract().response();

        assertError(response, 422, "required CNH");
    }

    @Test
    void shouldNotCreateAServiceOrderWithAnArrivalKmLowerThanTheLastRecorded() {
        prepareDriverAndVehicle();
        createCompletedOrder(userId, vehicleId, 300);

        Response response = api().body(completedOrderBody(userId, vehicleId, 200))
                .when().post(SERVICE_ORDERS)
                .then().extract().response();

        assertError(response, 422, "Km cannot be less than the last recorded");
    }

    @Test
    void shouldNotReduceTheKmOfTheVehicleOnUpdate() {
        prepareDriverAndVehicle();
        createCompletedOrder(userId, vehicleId, 300);
        long openOrder = createOpenOrder(userId, vehicleId);

        Response response = api().body(completedOrderBody(userId, vehicleId, 200))
                .when().put(SERVICE_ORDERS + BY_ID, openOrder)
                .then().extract().response();

        assertError(response, 422, "Cannot reduce vehicle km");
    }

    @Test
    void shouldRejectAnInvalidServiceType() {
        prepareDriverAndVehicle();
        Map<String, Object> body = orderBody(userId, vehicleId);
        body.put("serviceType", "UNKNOWN");

        api().body(body).when().post(SERVICE_ORDERS).then().statusCode(400);
    }

    @Test
    void shouldRejectAnInvalidMonth() {
        api().queryParam("month", 13).queryParam("year", 2026)
                .when().get(SERVICE_ORDERS + "/by-month")
                .then().statusCode(400);
    }

    @Test
    void shouldRejectMissingOrInvalidQueryParameters() {
        api().queryParam("month", 4)
                .when().get(SERVICE_ORDERS + "/by-month")
                .then().statusCode(400);
        api().queryParam("month", "abc").queryParam("year", 2026)
                .when().get(SERVICE_ORDERS + "/by-month")
                .then().statusCode(400);
        api().queryParam("dataInicio", "not-a-date").queryParam("dataFim", "2026-04-30")
                .when().get(SERVICE_ORDERS + "/count-by-interval")
                .then().statusCode(400);
        api().queryParam("dataInicio", "not-a-date")
                .when().get(CSV_PATH)
                .then().statusCode(400);
    }
}
