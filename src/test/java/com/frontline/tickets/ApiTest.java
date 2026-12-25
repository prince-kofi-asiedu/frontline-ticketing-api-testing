package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import io.qameta.allure.Allure;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;

// REST Assured reads JSON numbers as int and JSON decimals as float, so IDs here are int
// and prices are compared as floats.
@SpringBootTest(webEnvironment = RANDOM_PORT)
abstract class ApiTest {

    static final String KEY_HEADER = "Idempotency-Key";
    static final int MISSING_ID = TestData.number("missing.id");
    static final String BUYER = TestData.text("buyer.name");
    static final String EMAIL = TestData.text("buyer.email");

    private static final ZoneId ZONE = ZoneId.of(TestData.text("time.zone"));

    @LocalServerPort
    private int port;

    @BeforeEach
    void pointRestAssuredAtTheApi() {
        // A new RequestSpecBuilder copies the last test's spec, filters included
        RestAssured.reset();
        RestAssured.requestSpecification = Specs.request(port);
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    // Allure puts the method name in front of each CSV row's name. Use the row's own name.
    @BeforeEach
    void nameTheReportEntry(TestInfo test) {
        Allure.getLifecycle().updateTest(result -> result.setName(test.getDisplayName()));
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

    static Map<String, Object> eventBody(String name, String venue, LocalDateTime startsAt) {
        Map<String, Object> body = new HashMap<>();
        putIfPresent(body, "name", name);
        putIfPresent(body, "venue", venue);
        if (startsAt != null) {
            body.put("startsAt", startsAt.toString());
        }
        return body;
    }

    static Map<String, Object> eventBody(LocalDateTime startsAt) {
        return eventBody(TestData.text("event.name"), TestData.text("event.venue"), startsAt);
    }

    static Map<String, Object> ticketTypeBody(String name, String price, Integer capacity) {
        Map<String, Object> body = new HashMap<>();
        putIfPresent(body, "name", name);
        putIfPresent(body, "price", price);
        putIfPresent(body, "capacity", capacity);
        return body;
    }

    static Map<String, Object> claimBody(Integer ticketTypeId, String buyerName, String email) {
        Map<String, Object> body = new HashMap<>();
        putIfPresent(body, "ticketTypeId", ticketTypeId);
        putIfPresent(body, "buyerName", buyerName);
        putIfPresent(body, "buyerEmail", email);
        return body;
    }

    private static void putIfPresent(Map<String, Object> body, String field, Object value) {
        if (value != null) {
            body.put(field, value);
        }
    }

    int createEvent(LocalDateTime startsAt) {
        return given().body(eventBody(startsAt))
                .post(Endpoints.EVENTS)
                .then().spec(Specs.event(HttpStatus.CREATED))
                .extract().path("id");
    }

    int createTicketType(int eventId, int capacity) {
        Map<String, Object> body = ticketTypeBody(TestData.text("ticket-type.name"),
                TestData.text("ticket-type.price"), capacity);
        return given().body(body)
                .post(Endpoints.TICKET_TYPES, eventId)
                .then().spec(Specs.ticketType(HttpStatus.CREATED))
                .extract().path("id");
    }

    Sale openSale(int capacity) {
        int eventId = createEvent(nextYear());
        int ticketTypeId = createTicketType(eventId, capacity);
        return new Sale(eventId, ticketTypeId);
    }

    Response claim(Sale sale, String key, String buyerName) {
        return claim(sale.eventId(), key, sale.ticketTypeId(), buyerName);
    }

    Response claim(int eventId, String key, int ticketTypeId, String buyerName) {
        return given().header(KEY_HEADER, key)
                .body(claimBody(ticketTypeId, buyerName, EMAIL))
                .post(Endpoints.CLAIMS, eventId);
    }

    static int claimId(Response response) {
        return response.path("id");
    }

    int claimCount(int eventId) {
        List<Object> claims = given().get(Endpoints.CLAIMS, eventId)
                .then().spec(Specs.status(HttpStatus.OK))
                .extract().path("_embedded.claims");
        // An event with no claims has no _embedded field, so the list is null
        if (claims == null) {
            return 0;
        }
        return claims.size();
    }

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

    static int countStatus(List<Response> responses, HttpStatus status) {
        int count = 0;
        for (Response response : responses) {
            if (response.statusCode() == status.value()) {
                count++;
            }
        }
        return count;
    }

    static void assertError(Response response, HttpStatus status, String message) {
        response.then()
                .spec(Specs.error(status))
                .body("message", equalTo(message));
    }

    record Sale(int eventId, int ticketTypeId) {}
}
