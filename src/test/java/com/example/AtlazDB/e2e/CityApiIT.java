package com.example.AtlazDB.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

import org.junit.jupiter.api.Test;

import io.restassured.response.Response;

class CityApiIT extends AbstractE2ETest {

    private static final String CITY_NOT_FOUND = "City not found.";
    private static final String CITY_NAME = "Taubaté";
    private static final String CITY_UF = "SP";
    private static final String NAME = "name";

    // ------------------------------------------------------------------ main flows

    @Test
    void shouldCreateAndFindACity() {
        long id = api().body(cityBody(CITY_NAME, CITY_UF))
                .when().post(CITIES)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/" + SCHEMA_CITY))
                .body(NAME, equalTo(CITY_NAME))
                .body("uf", equalTo(CITY_UF))
                .extract().jsonPath().getLong("id");

        api().when().get(CITIES + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/" + SCHEMA_CITY))
                .body("id", equalTo((int) id))
                .body(NAME, equalTo(CITY_NAME));
    }

    @Test
    void shouldListTheCities() {
        createCity();
        api().body(cityBody("Pindamonhangaba", CITY_UF)).when().post(CITIES).then().statusCode(200);

        Response response = api().when().get(CITIES).then().statusCode(200).body("$", hasSize(2))
                .extract().response();

        assertEachMatchesSchema(response, SCHEMA_CITY);
    }

    @Test
    void shouldUpdateACity() {
        long id = createCity();

        api().body(cityBody(CITY_NAME, "RJ"))
                .when().put(CITIES + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/" + SCHEMA_CITY))
                .body("uf", equalTo("RJ"));

        api().when().get(CITIES + BY_ID, id)
                .then().statusCode(200)
                .body(NAME, equalTo(CITY_NAME));
    }

    @Test
    void shouldDeleteACity() {
        long id = createCity();

        api().when().delete(CITIES + BY_ID, id).then().statusCode(200);

        assertError(api().when().get(CITIES + BY_ID, id).then().extract().response(), 404, CITY_NOT_FOUND);
    }

    // ------------------------------------------------------------------ alternative flows

    @Test
    void shouldReturnAnEmptyListWithoutCities() {
        api().when().get(CITIES).then().statusCode(200).body("$", hasSize(0));
    }

    @Test
    void shouldAcceptDeletingACityThatDoesNotExist() {
        api().when().delete(CITIES + BY_ID, MISSING_ID).then().statusCode(200);
    }

    // ------------------------------------------------------------------ exception flows

    @Test
    void shouldReturnNotFoundForAMissingCity() {
        Response response = api().when().get(CITIES + BY_ID, MISSING_ID).then().extract().response();

        assertError(response, 404, CITY_NOT_FOUND);
    }

    @Test
    void shouldNotUpdateAMissingCity() {
        Response response = api().body(cityBody(CITY_NAME, CITY_UF))
                .when().put(CITIES + BY_ID, MISSING_ID)
                .then().extract().response();

        assertError(response, 404, CITY_NOT_FOUND);
    }

    @Test
    void shouldRejectACityWithAnInvalidUf() {
        Response response = api().body(cityBody(CITY_NAME, "SPX"))
                .when().post(CITIES)
                .then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldRejectACityWithoutName() {
        Response response = api().body(cityBody(null, CITY_UF))
                .when().post(CITIES)
                .then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldRejectAnInvalidIdentifier() {
        api().when().get(CITIES + BY_ID, "abc").then().statusCode(400);
    }

    @Test
    void shouldNotDeleteACityUsedByARefueling() {
        long cityId = createCity();
        long userId = createTechnician();
        long vehicleId = createVehicle(createModel(), "US01");
        createRefueling(userId, vehicleId, cityId, null);

        Response response = api().when().delete(CITIES + BY_ID, cityId).then().extract().response();

        assertError(response, 409, "data integrity");
        assertThat(api().when().get(CITIES + BY_ID, cityId).statusCode()).isEqualTo(200);
    }
}
