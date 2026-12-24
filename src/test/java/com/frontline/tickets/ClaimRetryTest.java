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

/** Proves that a retried claim never issues a second ticket. */
class ClaimRetryTest extends ApiTest {

    private Response firstClaim(Sale sale, String key) {
        Response first = claim(sale, key, BUYER);
        first.then().statusCode(201);
        return first;
    }

    /** A retry gets 200 and the same claim as the first request. */
    private static void assertRetryReturns(Response retry, Response first) {
        retry.then()
                .statusCode(200)
                .header("Location", equalTo(first.header("Location")))
                .body("id", equalTo(claimId(first)));
    }

    @Test
    @DisplayName("TC-API-002: Send the same claim again")
    void sameKeyReturnsTheFirstTicket() {
        Sale sale = openSale(2);
        String key = newKey();
        Response first = firstClaim(sale, key);
        assertRetryReturns(claim(sale, key, BUYER), first);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-003: Send the same claim again after the tickets sell out")
    void retryAfterSellOutReturnsTheFirstTicket() {
        Sale sale = openSale(1);
        String key = newKey();
        Response first = firstClaim(sale, key);
        assertRetryReturns(claim(sale, key, BUYER), first);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-027: Send 10 copies of one claim at the same moment")
    void copiesSentAtTheSameMomentIssueOneTicket() throws Exception {
        Sale sale = openSale(5);
        String key = newKey();
        List<Callable<Response>> copies = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            copies.add(() -> claim(sale, key, BUYER));
        }
        List<Response> responses = sendAtTheSameTime(copies);
        assertEquals(1, countStatus(responses, 201));
        assertEquals(9, countStatus(responses, 200));
        for (Response response : responses) {
            assertEquals(claimId(responses.get(0)), claimId(response));
        }
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-032: Send the same claim again after the event is deleted")
    void retryAfterTheEventIsDeletedReturnsTheFirstTicket() {
        Sale sale = openSale(2);
        String key = newKey();
        Response first = firstClaim(sale, key);
        given().delete("/api/events/{id}", sale.eventId()).then().statusCode(204);
        assertRetryReturns(claim(sale, key, BUYER), first);
    }

    @Test
    @DisplayName("TC-API-033: Send the same claim again after the event has started")
    void retryAfterTheEventStartsReturnsTheFirstTicket() {
        Sale sale = openSale(2);
        String key = newKey();
        Response first = firstClaim(sale, key);
        json().body(eventBody("Highlife Night", anHourAgo()))
                .put("/api/events/{id}", sale.eventId())
                .then().statusCode(200);
        assertRetryReturns(claim(sale, key, BUYER), first);
    }
}
