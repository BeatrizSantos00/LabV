package com.example.AtlazDB.e2e;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import org.junit.jupiter.api.Test;

import io.restassured.response.Response;

class ModelApiIT extends AbstractE2ETest {

    private static final String MODEL_NOT_FOUND = "Model not found.";
    private static final String MODEL_NAME = "modelName";
    private static final String BRAND_NAME = "brandName";

    // ------------------------------------------------------------------ main flows

    @Test
    void shouldCreateAndFindAModel() {
        long id = api().body(modelBody("Onix", "Chevrolet"))
                .when().post(MODELS)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/" + SCHEMA_MODEL))
                .body(MODEL_NAME, equalTo("Onix"))
                .body(BRAND_NAME, equalTo("Chevrolet"))
                .extract().jsonPath().getLong("id");

        api().when().get(MODELS + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/" + SCHEMA_MODEL))
                .body("id", equalTo((int) id))
                .body(MODEL_NAME, equalTo("Onix"));
    }

    @Test
    void shouldListTheModels() {
        createModel();
        api().body(modelBody("Strada", "Fiat")).when().post(MODELS).then().statusCode(200);

        Response response = api().when().get(MODELS).then().statusCode(200).body("$", hasSize(2))
                .extract().response();

        assertEachMatchesSchema(response, SCHEMA_MODEL);
    }

    @Test
    void shouldUpdateAModel() {
        long id = createModel();

        api().body(modelBody("Cruze", "Chevrolet"))
                .when().put(MODELS + BY_ID, id)
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/" + SCHEMA_MODEL))
                .body(MODEL_NAME, equalTo("Cruze"));

        api().when().get(MODELS + BY_ID, id)
                .then().statusCode(200)
                .body(MODEL_NAME, equalTo("Cruze"));
    }

    @Test
    void shouldDeleteAModel() {
        long id = createModel();

        api().when().delete(MODELS + BY_ID, id).then().statusCode(200);

        assertError(api().when().get(MODELS + BY_ID, id).then().extract().response(), 404, MODEL_NOT_FOUND);
    }

    // ------------------------------------------------------------------ alternative flow

    @Test
    void shouldReturnAnEmptyListWithoutModels() {
        api().when().get(MODELS).then().statusCode(200).body("$", hasSize(0));
    }

    // ------------------------------------------------------------------ exception flows

    @Test
    void shouldReturnNotFoundForAMissingModel() {
        assertError(api().when().get(MODELS + BY_ID, MISSING_ID).then().extract().response(), 404, MODEL_NOT_FOUND);
    }

    @Test
    void shouldNotUpdateAMissingModel() {
        Response response = api().body(modelBody("Cruze", "Chevrolet"))
                .when().put(MODELS + BY_ID, MISSING_ID)
                .then().extract().response();

        assertError(response, 404, MODEL_NOT_FOUND);
    }

    @Test
    void shouldRejectAModelWithoutName() {
        Response response = api().body(modelBody(null, "Chevrolet"))
                .when().post(MODELS)
                .then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldNotDeleteAModelUsedByAVehicle() {
        long modelId = createModel();
        createVehicle(modelId, "US01");

        Response response = api().when().delete(MODELS + BY_ID, modelId).then().extract().response();

        assertError(response, 409, "data integrity");
    }

    @Test
    void shouldRejectAMalformedBody() {
        api().body("[1, 2")
                .when().post(MODELS)
                .then().statusCode(400);
    }
}
