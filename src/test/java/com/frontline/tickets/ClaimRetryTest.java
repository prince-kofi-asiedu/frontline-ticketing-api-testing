package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.restassured.response.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ClaimRetryTest extends ApiTest {

    private static final int CAPACITY = TestData.number("ticket-type.capacity");
    private static final int LAST_PLACE = TestData.number("last-place.capacity");
    private static final int REQUESTS = TestData.number("race.requests");

    private Response firstClaim(Sale sale, String key) {
        Response first = claim(sale, key, BUYER);
        first.then().spec(Specs.status(HttpStatus.CREATED));
        return first;
    }

    private static void assertRetryReturns(Response retry, Response first) {
        retry.then()
                .spec(Specs.status(HttpStatus.OK))
                .header("Location", equalTo(first.header("Location")))
                .body("id", equalTo(claimId(first)));
    }

    @Test
    @DisplayName("TC-API-002: Send the same claim again")
    void sameKeyReturnsTheFirstTicket() {
        Sale sale = openSale(CAPACITY);
        String key = newKey();
        Response first = firstClaim(sale, key);
        assertRetryReturns(claim(sale, key, BUYER), first);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-003: Send the same claim again after the tickets sell out")
    void retryAfterSellOutReturnsTheFirstTicket() {
        Sale sale = openSale(LAST_PLACE);
        String key = newKey();
        Response first = firstClaim(sale, key);
        assertRetryReturns(claim(sale, key, BUYER), first);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-027: Send many copies of one claim at the same moment")
    void copiesSentAtTheSameMomentIssueOneTicket() throws Exception {
        Sale sale = openSale(TestData.number("race.places"));
        String key = newKey();
        List<Callable<Response>> copies = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            copies.add(() -> claim(sale, key, BUYER));
        }
        List<Response> responses = sendAtTheSameTime(copies);
        assertEquals(1, countStatus(responses, HttpStatus.CREATED));
        assertEquals(REQUESTS - 1, countStatus(responses, HttpStatus.OK));
        for (Response response : responses) {
            assertEquals(claimId(responses.get(0)), claimId(response));
        }
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-032: Send the same claim again after the event is deleted")
    void retryAfterTheEventIsDeletedReturnsTheFirstTicket() {
        Sale sale = openSale(CAPACITY);
        String key = newKey();
        Response first = firstClaim(sale, key);
        given().delete(Endpoints.EVENT, sale.eventId())
                .then().spec(Specs.status(HttpStatus.NO_CONTENT));
        assertRetryReturns(claim(sale, key, BUYER), first);
    }

    @Test
    @DisplayName("TC-API-033: Send the same claim again after the event has started")
    void retryAfterTheEventStartsReturnsTheFirstTicket() {
        Sale sale = openSale(CAPACITY);
        String key = newKey();
        Response first = firstClaim(sale, key);
        given().body(eventBody(anHourAgo()))
                .put(Endpoints.EVENT, sale.eventId())
                .then().spec(Specs.status(HttpStatus.OK));
        assertRetryReturns(claim(sale, key, BUYER), first);
    }
}
