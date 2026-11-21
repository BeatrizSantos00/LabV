package com.example.AtlazDB.e2e;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * Base of the system tests: starts the whole application against a PostgreSQL container
 * (Testcontainers) with the real Flyway migrations and exercises it through its REST API.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class AbstractE2ETest {

    static final String AUTH_LOGIN = "/auth/login";
    static final String USERS = "/users";
    static final String CITIES = "/cities";
    static final String MODELS = "/models";
    static final String VEHICLES = "/vehicles";
    static final String SERVICE_ORDERS = "/service-orders";
    static final String REFUELINGS = "/refuelings";
    static final String DASHBOARD = "/dashboard";
    static final String BY_ID = "/{id}";

    static final String SCHEMA_ERROR = "error.json";
    static final String SCHEMA_USER = "user.json";
    static final String SCHEMA_USER_RESPONSE = "user-response.json";
    static final String SCHEMA_CITY = "city.json";
    static final String SCHEMA_MODEL = "model.json";
    static final String SCHEMA_VEHICLE = "vehicle.json";
    static final String SCHEMA_SERVICE_ORDER = "service-order.json";
    static final String SCHEMA_REFUELING = "refueling.json";

    static final String DEPARTURE_DATE = "2026-04-02T08:00:00";
    static final String RETURN_DATE = "2026-04-02T18:00:00";
    static final String REFUELING_DATE = "2026-04-02T17:36:17";
    static final long MISSING_ID = 999_999L;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @SuppressWarnings("resource") // the container lives for the whole JVM and is removed by Ryuk
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void prepareEnvironment() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;
        RestAssured.basePath = "/api";

        jdbcTemplate.execute("TRUNCATE TABLE abastecimento, ordem_servico, usuario_cnh, viatura, modelo, cidade, usuario"
                + " RESTART IDENTITY CASCADE");
    }

    // ---------------------------------------------------------------- request helpers

    static RequestSpecification api() {
        return given().contentType(ContentType.JSON);
    }

    static void assertMatchesSchema(String json, String schema) {
        MatcherAssert.assertThat(json, matchesJsonSchemaInClasspath("schemas/" + schema));
    }

    /** Validates every element of a JSON array against a schema. */
    static void assertEachMatchesSchema(Response response, String schema) {
        try {
            JsonNode root = MAPPER.readTree(response.asString());
            for (JsonNode item : root) {
                assertMatchesSchema(item.toString(), schema);
            }
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Response is not valid JSON", ex);
        }
    }

    /** Asserts a standard error response (status, JSON schema and message). */
    static void assertError(Response response, int status, String messageFragment) {
        MatcherAssert.assertThat(response.statusCode(), equalTo(status));
        assertMatchesSchema(response.asString(), SCHEMA_ERROR);
        MatcherAssert.assertThat(response.jsonPath().getInt("status"), equalTo(status));
        MatcherAssert.assertThat(response.jsonPath().getString("message"), containsString(messageFragment));
    }

    // ---------------------------------------------------------------- request bodies

    static Map<String, Object> cityBody(String name, String uf) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("uf", uf);
        return body;
    }

    static Map<String, Object> modelBody(String model, String brand) {
        Map<String, Object> body = new HashMap<>();
        body.put("nameModel", model);
        body.put("nameBrand", brand);
        return body;
    }

    static Map<String, Object> userBody(String email, String registration, String profile, List<String> cnhTypes) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", "User " + registration);
        body.put("registrationNumber", registration);
        body.put("email", email);
        body.put("passwordHash", "secret-" + registration);
        body.put("profile", profile);
        body.put("cnhTypes", cnhTypes);
        return body;
    }

    static Map<String, Object> vehicleBody(long modelId, String prefix) {
        Map<String, Object> body = new HashMap<>();
        body.put("prefix", prefix);
        body.put("type", "UTILITARIO");
        body.put("modelId", modelId);
        body.put("fuelType", "GASOLINA");
        return body;
    }

    static Map<String, Object> orderBody(long userId, long vehicleId) {
        Map<String, Object> body = new HashMap<>();
        body.put("serviceType", "AUDITORIA");
        body.put("destinationLocation", "Taubaté");
        body.put("justification", "Audit visit");
        body.put("requester", "Requester");
        body.put("departureKm", 100);
        body.put("departureDate", DEPARTURE_DATE);
        body.put("userId", userId);
        body.put("vehicleId", vehicleId);
        return body;
    }

    static Map<String, Object> completedOrderBody(long userId, long vehicleId, int arrivalKm) {
        Map<String, Object> body = orderBody(userId, vehicleId);
        body.put("arrivalKm", arrivalKm);
        body.put("returnDate", RETURN_DATE);
        return body;
    }

    static Map<String, Object> refuelingBody(long userId, long vehicleId, long cityId) {
        Map<String, Object> body = new HashMap<>();
        body.put("dateTime", REFUELING_DATE);
        body.put("liters", 40);
        body.put("totalValue", 240);
        body.put("receiptNumber", "NF-100");
        body.put("userId", userId);
        body.put("vehicleId", vehicleId);
        body.put("cityId", cityId);
        return body;
    }

    // ---------------------------------------------------------------- fixtures created through the API

    private static long create(String path, Map<String, Object> body) {
        return api().body(body).when().post(path).then().statusCode(200).extract().jsonPath().getLong("id");
    }

    static long createCity() {
        return create(CITIES, cityBody("São José dos Campos", "SP"));
    }

    static long createModel() {
        return create(MODELS, modelBody("Prisma", "Chevrolet"));
    }

    static long createUser(String email, String registration, String profile, String... cnhTypes) {
        return create(USERS, userBody(email, registration, profile, List.of(cnhTypes)));
    }

    static long createTechnician() {
        return createUser("technician@atlaz.com", "T001", "TECNICO", "B");
    }

    static long createVehicle(long modelId, String prefix) {
        return create(VEHICLES, vehicleBody(modelId, prefix));
    }

    static long createOpenOrder(long userId, long vehicleId) {
        return create(SERVICE_ORDERS, orderBody(userId, vehicleId));
    }

    static long createCompletedOrder(long userId, long vehicleId, int arrivalKm) {
        return create(SERVICE_ORDERS, completedOrderBody(userId, vehicleId, arrivalKm));
    }

    static long createRefueling(long userId, long vehicleId, long cityId, Long serviceOrderId) {
        Map<String, Object> body = refuelingBody(userId, vehicleId, cityId);
        if (serviceOrderId != null) {
            body.put("serviceOrderId", serviceOrderId);
        }
        return create(REFUELINGS, body);
    }
}
