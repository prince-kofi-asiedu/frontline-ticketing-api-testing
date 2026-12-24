package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * The parent of every test class. It starts the real API on a free port, and the tests send
 * it HTTP requests, as the website does.
 *
 * <p>Each test creates its own event and ticket type. Tests do not depend on each other or on
 * the sample data.
 *
 * <p>REST Assured reads JSON numbers as {@code int} and JSON decimals as {@code float}. That is
 * why IDs here are {@code int} and the tests compare prices with values such as {@code 150.0f}.
 */
@SpringBootTest(webEnvironment = RANDOM_PORT)
abstract class ApiTest {

    static final int MISSING_ID = 99999;
    static final String BUYER = "Ama Mensah";
    static final String EMAIL = "ama@example.com";
    static final String KEY_HEADER = "Idempotency-Key";

    // The API reads start times as local times in this zone. See tickets.time-zone.
    private static final ZoneId ZONE = ZoneId.of("Africa/Accra");

    @LocalServerPort
    private int port;

    @BeforeEach
    void pointRestAssuredAtTheApi() {
        RestAssured.port = port;
    }

    /** Starts a request that sends a JSON body. */
    static RequestSpecification json() {
        return given().contentType(ContentType.JSON);
    }

    static LocalDateTime nextYear() {
        return LocalDateTime.now(ZONE).plusYears(1).truncatedTo(ChronoUnit.SECONDS);
    }

    static LocalDateTime anHourAgo() {
        return LocalDateTime.now(ZONE).minusHours(1).truncatedTo(ChronoUnit.SECONDS);
    }

    static String newKey() {
        return UUID.randomUUID().toString();
    }

    static Map<String, Object> eventBody(String name, LocalDateTime startsAt) {
        return Map.of("name", name, "venue", "Accra Arena", "startsAt", startsAt.toString());
    }

    static Map<String, Object> ticketTypeBody(String name, String price, int capacity) {
        return Map.of("name", name, "price", price, "capacity", capacity);
    }

    static Map<String, Object> claimBody(int ticketTypeId, String buyerName) {
        return Map.of("ticketTypeId", ticketTypeId, "buyerName", buyerName, "buyerEmail", EMAIL);
    }

    int createEvent(LocalDateTime startsAt) {
        return json().body(eventBody("Highlife Night", startsAt))
                .post("/api/events")
                .then().statusCode(201)
                .extract().path("id");
    }

    int createTicketType(int eventId, int capacity) {
        return json().body(ticketTypeBody("General admission", "150.00", capacity))
                .post("/api/events/{eventId}/ticket-types", eventId)
                .then().statusCode(201)
                .extract().path("id");
    }

    /** Creates an event one year ahead with one ticket type that has {@code capacity} places. */
    Sale openSale(int capacity) {
        int eventId = createEvent(nextYear());
        int ticketTypeId = createTicketType(eventId, capacity);
        return new Sale(eventId, ticketTypeId);
    }

    Response claim(Sale sale, String key, String buyerName) {
        return claim(sale.eventId(), key, sale.ticketTypeId(), buyerName);
    }

    Response claim(int eventId, String key, int ticketTypeId, String buyerName) {
        return json().header(KEY_HEADER, key)
                .body(claimBody(ticketTypeId, buyerName))
                .post("/api/events/{eventId}/claims", eventId);
    }

    static int claimId(Response response) {
        return response.path("id");
    }

    int claimCount(int eventId) {
        List<Object> claims = given().get("/api/events/{eventId}/claims", eventId)
                .then().statusCode(200)
                .extract().path("_embedded.claims");
        // An event with no claims has no _embedded field, so the list is null
        if (claims == null) {
            return 0;
        }
        return claims.size();
    }

    /** Sends every request from its own thread at the same time and returns the responses. */
    static List<Response> sendAtTheSameTime(List<Callable<Response>> requests)
            throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(requests.size());
        try {
            List<Response> responses = new ArrayList<>();
            for (Future<Response> future : threads.invokeAll(requests)) {
                responses.add(future.get());
            }
            return responses;
        } finally {
            threads.shutdown();
        }
    }

    static int countStatus(List<Response> responses, int status) {
        int count = 0;
        for (Response response : responses) {
            if (response.statusCode() == status) {
                count++;
            }
        }
        return count;
    }

    /** Checks the status, the message, and that the body matches the error schema. */
    static void assertError(Response response, int status, String message) {
        response.then()
                .statusCode(status)
                .body(matchesJsonSchemaInClasspath("schemas/error.json"))
                .body("status", equalTo(status))
                .body("message", equalTo(message));
    }

    /** The IDs of an event and of one ticket type on sale for it. */
    record Sale(int eventId, int ticketTypeId) {}
}
