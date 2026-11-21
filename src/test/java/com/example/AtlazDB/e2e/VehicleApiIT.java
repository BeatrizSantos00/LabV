package com.example.AtlazDB.e2e;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

class VehicleApiIT extends AbstractE2ETest {

    private static final String VEHICLE_NOT_FOUND = "Vehicle not found.";
    private static final String MODEL_NOT_FOUND = "Model not found.";
    private static final String PREFIX_ONE = "US01";
    private static final String STATUS = "status";
    private static final String KM = "km";
    private static final String KM_TROCA_OLEO = "kmTrocaOleo";
    private static final String DISPONIVEL = "DISPONIVEL";
    private static final String SCHEMA = "schemas/";
    private static final String KM_TROCA_OLEO_PATH = "/km-troca-oleo";
    private static final double TOLERANCE = 0.001;

    private long modelId;

    private long vehicleId(String prefix) {
        return createVehicle(modelId(), prefix);
    }

    private long modelId() {
        if (modelId == 0) {
            modelId = createModel();
        }
        return modelId;
    }

    // ------------------------------------------------------------------ main flows

    @Test
    void shouldCreateAVehicleWithDefaultValues() {
        JsonPath json = api().body(vehicleBody(modelId(), PREFIX_ONE))
                .when().post(VEHICLES)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_VEHICLE))
                .body("prefix", equalTo(PREFIX_ONE))
                .body("model", equalTo("Prisma"))
                .body("brand", equalTo("Chevrolet"))
                .body(STATUS, equalTo(DISPONIVEL))
                .body("tipoCnhNecessaria", equalTo("B"))
                .body("fuelType", equalTo("GASOLINA"))
                .extract().jsonPath();

        assertThat(json.getDouble(KM)).isCloseTo(0.0, within(TOLERANCE));
        assertThat(json.getDouble(KM_TROCA_OLEO)).isCloseTo(10000.0, within(TOLERANCE));
    }

    @Test
    void shouldCreateAVehicleWithInformedValues() {
        Map<String, Object> body = vehicleBody(modelId(), PREFIX_ONE);
        body.put(STATUS, "MANUTENCAO");
        body.put(KM, 1500.5);
        body.put("tipoCnhNecessaria", "D");
        body.put(KM_TROCA_OLEO, 20000);

        JsonPath json = api().body(body)
                .when().post(VEHICLES)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_VEHICLE))
                .body(STATUS, equalTo("MANUTENCAO"))
                .body("tipoCnhNecessaria", equalTo("D"))
                .extract().jsonPath();

        assertThat(json.getDouble(KM)).isCloseTo(1500.5, within(TOLERANCE));
        assertThat(json.getDouble(KM_TROCA_OLEO)).isCloseTo(20000.0, within(TOLERANCE));
    }

    @Test
    void shouldFindAVehicleById() {
        long id = vehicleId(PREFIX_ONE);

        api().when().get(VEHICLES + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_VEHICLE))
                .body("id", equalTo((int) id))
                .body("prefix", equalTo(PREFIX_ONE))
                .body("modelId", equalTo((int) modelId()));
    }

    @Test
    void shouldListTheVehicles() {
        vehicleId(PREFIX_ONE);
        vehicleId("US02");

        Response response = api().when().get(VEHICLES).then().statusCode(200).body("$", hasSize(2))
                .extract().response();

        assertEachMatchesSchema(response, SCHEMA_VEHICLE);
    }

    @Test
    void shouldUpdateAVehicle() {
        long id = vehicleId(PREFIX_ONE);
        Map<String, Object> body = vehicleBody(modelId(), "US99");
        body.put(STATUS, "MANUTENCAO");
        body.put(KM, 300);
        body.put("tipoCnhNecessaria", "C");

        api().body(body)
                .when().put(VEHICLES + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_VEHICLE))
                .body("prefix", equalTo("US99"))
                .body(STATUS, equalTo("MANUTENCAO"))
                .body("tipoCnhNecessaria", equalTo("C"));

        JsonPath reloaded = api().when().get(VEHICLES + BY_ID, id).then().statusCode(200).extract().jsonPath();
        assertThat(reloaded.getDouble(KM)).isCloseTo(300.0, within(TOLERANCE));
    }

    @Test
    void shouldDeleteAVehicle() {
        long id = vehicleId(PREFIX_ONE);

        api().when().delete(VEHICLES + BY_ID, id).then().statusCode(204);

        assertError(api().when().get(VEHICLES + BY_ID, id).then().extract().response(), 404, VEHICLE_NOT_FOUND);
    }

    @Test
    void shouldListTheVehicleStatuses() {
        api().when().get(VEHICLES + "/vehicle-status")
                .then().statusCode(200)
                .body("$", contains(DISPONIVEL, "MANUTENCAO", "EM_USO", "DESATIVADA"));
    }

    @Test
    void shouldListOnlyTheAvailableVehiclesCompatibleWithTheUserCnh() {
        long userId = createUser("driver@atlaz.com", "D001", "TECNICO", "B");
        vehicleId(PREFIX_ONE);
        Map<String, Object> inMaintenance = vehicleBody(modelId(), "US02");
        inMaintenance.put(STATUS, "MANUTENCAO");
        api().body(inMaintenance).when().post(VEHICLES).then().statusCode(200);
        Map<String, Object> needsCnhD = vehicleBody(modelId(), "US03");
        needsCnhD.put("tipoCnhNecessaria", "D");
        api().body(needsCnhD).when().post(VEHICLES).then().statusCode(200);

        Response response = api().when().get(VEHICLES + "/available/{userId}", userId)
                .then().statusCode(200)
                .body("$", hasSize(1))
                .body("[0].prefix", equalTo(PREFIX_ONE))
                .extract().response();

        assertEachMatchesSchema(response, SCHEMA_VEHICLE);
    }

    @Test
    void shouldUpdateTheOilChangeKm() {
        long id = vehicleId(PREFIX_ONE);

        JsonPath json = api().body("30000")
                .when().patch(VEHICLES + BY_ID + KM_TROCA_OLEO_PATH, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_VEHICLE))
                .extract().jsonPath();

        assertThat(json.getDouble(KM_TROCA_OLEO)).isCloseTo(30000.0, within(TOLERANCE));
    }

    // ------------------------------------------------------------------ alternative flows

    @Test
    void shouldReturnAnEmptyListWithoutVehicles() {
        api().when().get(VEHICLES).then().statusCode(200).body("$", hasSize(0));
    }

    @Test
    void shouldReturnZeroAsTheAverageConsumptionWithoutRefuelings() {
        long id = vehicleId(PREFIX_ONE);

        Double average = api().when().get(VEHICLES + BY_ID + "/average-consumption", id)
                .then().statusCode(200)
                .extract().as(Double.class);

        assertThat(average).isCloseTo(0.0, within(TOLERANCE));
    }

    @Test
    void shouldAllowDeactivatingAVehicleWithoutOpenServiceOrders() {
        long id = vehicleId(PREFIX_ONE);
        Map<String, Object> body = vehicleBody(modelId(), PREFIX_ONE);
        body.put(STATUS, "DESATIVADA");

        api().body(body)
                .when().put(VEHICLES + BY_ID, id)
                .then().statusCode(200)
                .body(STATUS, equalTo("DESATIVADA"));
    }

    @Test
    void shouldKeepTheStoredValuesWhenTheyAreNotInformedOnUpdate() {
        long id = vehicleId(PREFIX_ONE);

        JsonPath json = api().body(vehicleBody(modelId(), "US77"))
                .when().put(VEHICLES + BY_ID, id)
                .then().statusCode(200)
                .body(STATUS, equalTo(DISPONIVEL))
                .body("tipoCnhNecessaria", equalTo("B"))
                .extract().jsonPath();

        assertThat(json.getDouble(KM)).isCloseTo(0.0, within(TOLERANCE));
    }

    // ------------------------------------------------------------------ exception flows

    @Test
    void shouldReturnNotFoundForAMissingVehicle() {
        Response response = api().when().get(VEHICLES + BY_ID, MISSING_ID).then().extract().response();

        assertError(response, 404, VEHICLE_NOT_FOUND);
    }

    @Test
    void shouldNotUpdateAMissingVehicle() {
        Response response = api().body(vehicleBody(modelId(), PREFIX_ONE))
                .when().put(VEHICLES + BY_ID, MISSING_ID)
                .then().extract().response();

        assertError(response, 404, VEHICLE_NOT_FOUND);
    }

    @Test
    void shouldNotUpdateAVehicleWithAMissingModel() {
        long id = vehicleId(PREFIX_ONE);

        Response response = api().body(vehicleBody(MISSING_ID, PREFIX_ONE))
                .when().put(VEHICLES + BY_ID, id)
                .then().extract().response();

        assertError(response, 404, MODEL_NOT_FOUND);
    }

    @Test
    void shouldNotCreateAVehicleWithAMissingModel() {
        Response response = api().body(vehicleBody(MISSING_ID, PREFIX_ONE))
                .when().post(VEHICLES)
                .then().extract().response();

        assertError(response, 404, MODEL_NOT_FOUND);
    }

    @Test
    void shouldNotCreateAVehicleWithoutModel() {
        Map<String, Object> body = vehicleBody(modelId(), PREFIX_ONE);
        body.remove("modelId");

        Response response = api().body(body).when().post(VEHICLES).then().extract().response();

        assertError(response, 400, "Invalid request data");
    }

    @Test
    void shouldRejectADuplicatedPrefix() {
        vehicleId(PREFIX_ONE);

        Response response = api().body(vehicleBody(modelId(), PREFIX_ONE))
                .when().post(VEHICLES)
                .then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldRejectAVehicleWithoutFuelType() {
        Map<String, Object> body = vehicleBody(modelId(), PREFIX_ONE);
        body.remove("fuelType");

        Response response = api().body(body).when().post(VEHICLES).then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldRejectAnInvalidVehicleType() {
        Map<String, Object> body = vehicleBody(modelId(), PREFIX_ONE);
        body.put("type", "SPACESHIP");

        api().body(body).when().post(VEHICLES).then().statusCode(400);
    }

    @Test
    void shouldNotDeactivateAVehicleWithAnOpenServiceOrder() {
        long userId = createTechnician();
        long id = vehicleId(PREFIX_ONE);
        createOpenOrder(userId, id);
        Map<String, Object> body = vehicleBody(modelId(), PREFIX_ONE);
        body.put(STATUS, "DESATIVADA");

        Response response = api().body(body).when().put(VEHICLES + BY_ID, id).then().extract().response();

        assertError(response, 422, "Ordem de Serviço em andamento");
    }

    @Test
    void shouldNotDeleteAVehicleWithServiceOrders() {
        long userId = createTechnician();
        long id = vehicleId(PREFIX_ONE);
        createOpenOrder(userId, id);

        Response response = api().when().delete(VEHICLES + BY_ID, id).then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldNotListAvailableVehiclesForAMissingUser() {
        Response response = api().when().get(VEHICLES + "/available/{userId}", MISSING_ID)
                .then().extract().response();

        assertError(response, 404, "User not found.");
    }

    @Test
    void shouldNotUpdateTheOilChangeKmOfAMissingVehicle() {
        Response response = api().body("30000")
                .when().patch(VEHICLES + BY_ID + KM_TROCA_OLEO_PATH, MISSING_ID)
                .then().extract().response();

        assertError(response, 404, VEHICLE_NOT_FOUND);
    }

    @Test
    void shouldRejectAnInvalidOilChangeKm() {
        long id = vehicleId(PREFIX_ONE);

        api().body("abc")
                .when().patch(VEHICLES + BY_ID + KM_TROCA_OLEO_PATH, id)
                .then().statusCode(400);
    }
}
