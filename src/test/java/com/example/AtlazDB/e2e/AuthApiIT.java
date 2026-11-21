package com.example.AtlazDB.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.restassured.response.Response;

class AuthApiIT extends AbstractE2ETest {

    private static final String ADMIN_EMAIL = "admin@atlaz.com";
    private static final String ADMIN_REGISTRATION = "A001";
    private static final String ADMIN_SECRET = "secret-A001";
    private static final String INVALID_CREDENTIALS = "Credenciais inválidas";
    private static final String LOGIN_SCHEMA = "login-response.json";

    private static Map<String, Object> credentials(String email, String secret) {
        return Map.of("email", email, "password", secret);
    }

    // ------------------------------------------------------------------ main flow

    @Test
    void shouldLoginAnAdministrator() {
        long id = createUser(ADMIN_EMAIL, ADMIN_REGISTRATION, "ADMIN", "B");

        Response response = api().body(credentials(ADMIN_EMAIL, ADMIN_SECRET))
                .when().post(AUTH_LOGIN)
                .then().statusCode(200)
                .body("profile", equalTo("ADMIN"))
                .body("name", equalTo("User A001"))
                .extract().response();

        assertMatchesSchema(response.asString(), LOGIN_SCHEMA);
        assertThat(response.jsonPath().getLong("id")).isEqualTo(id);
    }

    // ------------------------------------------------------------------ alternative flows

    @Test
    void shouldLoginATechnicianWithTheTechnicianProfile() {
        createUser("tech@atlaz.com", "T001", "TECNICO", "B", "D");

        Response response = api().body(credentials("tech@atlaz.com", "secret-T001"))
                .when().post(AUTH_LOGIN)
                .then().statusCode(200)
                .body("profile", equalTo("TECNICO"))
                .extract().response();

        assertMatchesSchema(response.asString(), LOGIN_SCHEMA);
    }

    @Test
    void shouldKeepAccessOfAUserAfterHisDataIsUpdated() {
        long id = createUser(ADMIN_EMAIL, ADMIN_REGISTRATION, "ADMIN", "B");
        Map<String, Object> update = userBody(ADMIN_EMAIL, ADMIN_REGISTRATION, "ADMIN", List.of("B"));
        update.put("passwordHash", "new-secret");
        api().body(update).when().put(USERS + BY_ID, id).then().statusCode(200);

        api().body(credentials(ADMIN_EMAIL, "new-secret"))
                .when().post(AUTH_LOGIN)
                .then().statusCode(200);
        api().body(credentials(ADMIN_EMAIL, ADMIN_SECRET))
                .when().post(AUTH_LOGIN)
                .then().statusCode(401);
    }

    // ------------------------------------------------------------------ exception flows

    @Test
    void shouldRejectAWrongSecret() {
        createUser(ADMIN_EMAIL, ADMIN_REGISTRATION, "ADMIN", "B");

        Response response = api().body(credentials(ADMIN_EMAIL, "wrong"))
                .when().post(AUTH_LOGIN)
                .then().extract().response();

        assertError(response, 401, INVALID_CREDENTIALS);
    }

    @Test
    void shouldRejectAnUnknownEmail() {
        Response response = api().body(credentials("nobody@atlaz.com", ADMIN_SECRET))
                .when().post(AUTH_LOGIN)
                .then().extract().response();

        assertError(response, 401, INVALID_CREDENTIALS);
    }

    @Test
    void shouldRejectALoginWithoutCredentials() {
        Response response = api().body(Map.of())
                .when().post(AUTH_LOGIN)
                .then().extract().response();

        assertError(response, 401, INVALID_CREDENTIALS);
    }

    @Test
    void shouldRejectARequestWithoutBody() {
        api().when().post(AUTH_LOGIN)
                .then().statusCode(400);
    }

    @Test
    void shouldRejectAMalformedBody() {
        api().body("{not-a-json")
                .when().post(AUTH_LOGIN)
                .then().statusCode(400);
    }
}
