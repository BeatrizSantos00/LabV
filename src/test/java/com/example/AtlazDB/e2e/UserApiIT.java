package com.example.AtlazDB.e2e;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.restassured.response.Response;

class UserApiIT extends AbstractE2ETest {

    private static final String USER_NOT_FOUND = "User not found.";
    private static final String EMAIL = "user@atlaz.com";
    private static final String REGISTRATION = "U001";
    private static final String USER_STATUS = "userStatus";
    private static final String DISPONIVEL = "DISPONIVEL";
    private static final String DESLIGADO = "DESLIGADO";
    private static final String SCHEMA = "schemas/";

    private static Map<String, Object> bodyWithStatus(String status) {
        Map<String, Object> body = userBody(EMAIL, REGISTRATION, "TECNICO", List.of("B"));
        body.put(USER_STATUS, status);
        return body;
    }

    // ------------------------------------------------------------------ main flows

    @Test
    void shouldCreateAUserAsAvailableByDefault() {
        api().body(userBody(EMAIL, REGISTRATION, "TECNICO", List.of("B", "D")))
                .when().post(USERS)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_USER))
                .body("email", equalTo(EMAIL))
                .body("registration", equalTo(REGISTRATION))
                .body("profile", equalTo("TECNICO"))
                .body(USER_STATUS, equalTo(DISPONIVEL))
                .body("cnhTypes", containsInAnyOrder("B", "D"));
    }

    @Test
    void shouldFindAUserById() {
        long id = createUser(EMAIL, REGISTRATION, "TECNICO", "B");

        api().when().get(USERS + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_USER_RESPONSE))
                .body("id", equalTo((int) id))
                .body("registrationNumber", equalTo(REGISTRATION))
                .body("cnhTypes", contains("B"));
    }

    @Test
    void shouldListTheUsersWithoutExposingThePasswordHash() {
        createUser(EMAIL, REGISTRATION, "TECNICO", "B");
        createUser("admin@atlaz.com", "A001", "ADMIN", "A");

        Response response = api().when().get(USERS)
                .then().statusCode(200)
                .body("$", hasSize(2))
                .extract().response();

        assertEachMatchesSchema(response, SCHEMA_USER_RESPONSE);
        assertThat(response.asString()).doesNotContain("passwordHash");
    }

    @Test
    void shouldUpdateAUser() {
        long id = createUser(EMAIL, REGISTRATION, "TECNICO", "B");
        Map<String, Object> body = userBody(EMAIL, REGISTRATION, "ADMIN", List.of("A", "B"));
        body.put("name", "Renamed User");

        api().body(body)
                .when().put(USERS + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath(SCHEMA + SCHEMA_USER))
                .body("name", equalTo("Renamed User"))
                .body("profile", equalTo("ADMIN"));

        api().when().get(USERS + BY_ID, id)
                .then().statusCode(200)
                .body("name", equalTo("Renamed User"))
                .body("cnhTypes", containsInAnyOrder("A", "B"));
    }

    @Test
    void shouldDeleteAUser() {
        long id = createUser(EMAIL, REGISTRATION, "TECNICO", "B");

        api().when().delete(USERS + BY_ID, id).then().statusCode(200);

        assertError(api().when().get(USERS + BY_ID, id).then().extract().response(), 404, USER_NOT_FOUND);
    }

    @Test
    void shouldListTheUserStatuses() {
        api().when().get(USERS + "/user-status")
                .then().statusCode(200)
                .body("$", contains(DISPONIVEL, "EM_CAMPO", DESLIGADO));
    }

    // ------------------------------------------------------------------ alternative flows

    @Test
    void shouldCreateAUserWithAnInformedStatus() {
        api().body(bodyWithStatus("EM_CAMPO"))
                .when().post(USERS)
                .then().statusCode(200)
                .body(USER_STATUS, equalTo("EM_CAMPO"));
    }

    @Test
    void shouldDeactivateAUserWithoutOpenServiceOrders() {
        long id = createUser(EMAIL, REGISTRATION, "TECNICO", "B");

        api().body(bodyWithStatus(DESLIGADO))
                .when().put(USERS + BY_ID, id)
                .then().statusCode(200)
                .body(USER_STATUS, equalTo(DESLIGADO));
    }

    @Test
    void shouldKeepTheStatusWhenItIsNotInformedOnUpdate() {
        long id = createUser(EMAIL, REGISTRATION, "TECNICO", "B");
        api().body(bodyWithStatus("EM_CAMPO")).when().put(USERS + BY_ID, id).then().statusCode(200);

        api().body(userBody(EMAIL, REGISTRATION, "TECNICO", List.of("B")))
                .when().put(USERS + BY_ID, id)
                .then().statusCode(200)
                .body(USER_STATUS, equalTo("EM_CAMPO"));
    }

    // ------------------------------------------------------------------ exception flows

    @Test
    void shouldReturnNotFoundForAMissingUser() {
        assertError(api().when().get(USERS + BY_ID, MISSING_ID).then().extract().response(), 404, USER_NOT_FOUND);
    }

    @Test
    void shouldNotUpdateAMissingUser() {
        Response response = api().body(userBody(EMAIL, REGISTRATION, "TECNICO", List.of("B")))
                .when().put(USERS + BY_ID, MISSING_ID)
                .then().extract().response();

        assertError(response, 404, USER_NOT_FOUND);
    }

    @Test
    void shouldRejectADuplicatedEmail() {
        createUser(EMAIL, REGISTRATION, "TECNICO", "B");

        Response response = api().body(userBody(EMAIL, "U002", "TECNICO", List.of("B")))
                .when().post(USERS)
                .then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldRejectADuplicatedRegistration() {
        createUser(EMAIL, REGISTRATION, "TECNICO", "B");

        Response response = api().body(userBody("other@atlaz.com", REGISTRATION, "TECNICO", List.of("B")))
                .when().post(USERS)
                .then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldRejectAUserWithoutName() {
        Map<String, Object> body = userBody(EMAIL, REGISTRATION, "TECNICO", List.of("B"));
        body.put("name", null);

        Response response = api().body(body).when().post(USERS).then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldRejectAnInvalidStatusOnCreate() {
        Response response = api().body(bodyWithStatus("INVALID"))
                .when().post(USERS)
                .then().extract().response();

        assertError(response, 422, "Invalid user status: INVALID");
    }

    @Test
    void shouldRejectAnInvalidStatusOnUpdate() {
        long id = createUser(EMAIL, REGISTRATION, "TECNICO", "B");

        Response response = api().body(bodyWithStatus("INVALID"))
                .when().put(USERS + BY_ID, id)
                .then().extract().response();

        assertError(response, 422, "Invalid user status: INVALID");
    }

    @Test
    void shouldRejectAnInvalidProfile() {
        api().body(userBody(EMAIL, REGISTRATION, "INVALID", List.of("B")))
                .when().post(USERS)
                .then().statusCode(400);
    }

    @Test
    void shouldNotDeactivateAUserWithAnOpenServiceOrder() {
        long userId = createUser(EMAIL, REGISTRATION, "TECNICO", "B");
        long vehicleId = createVehicle(createModel(), "US01");
        createOpenOrder(userId, vehicleId);

        Response response = api().body(bodyWithStatus(DESLIGADO))
                .when().put(USERS + BY_ID, userId)
                .then().extract().response();

        assertError(response, 422, "Ordem de Serviço em andamento");
    }

    @Test
    void shouldNotDeleteAUserWithServiceOrders() {
        long userId = createUser(EMAIL, REGISTRATION, "TECNICO", "B");
        long vehicleId = createVehicle(createModel(), "US01");
        createOpenOrder(userId, vehicleId);

        Response response = api().when().delete(USERS + BY_ID, userId).then().extract().response();

        assertError(response, 409, "data integrity");
    }
}
