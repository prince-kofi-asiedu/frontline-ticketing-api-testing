package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Checks that each kind of response has the shape its schema describes. The schemas are in
 * src/test/resources/schemas. They allow extra fields, so new fields do not break these tests.
 */
class ResponseSchemaTest extends ApiTest {

    @Test
    @DisplayName("TC-API-042: A new event matches the event schema")
    void newEventMatchesTheSchema() {
        json().body(eventBody("Highlife Night", nextYear()))
                .post("/api/events")
                .then()
                .statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/event.json"));
    }

    @Test
    @DisplayName("TC-API-043: The list of events matches the event list schema")
    void eventListMatchesTheSchema() {
        createEvent(nextYear());
        given().get("/api/events")
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/event-list.json"));
    }

    @Test
    @DisplayName("TC-API-044: A ticket type matches the ticket type schema")
    void ticketTypeMatchesTheSchema() {
        Sale sale = openSale(5);
        given().get("/api/events/{eventId}/ticket-types/{id}",
                        sale.eventId(), sale.ticketTypeId())
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/ticket-type.json"));
    }

    @Test
    @DisplayName("TC-API-045: A new claim matches the claim schema")
    void newClaimMatchesTheSchema() {
        Sale sale = openSale(5);
        claim(sale, newKey(), BUYER)
                .then()
                .statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/claim.json"));
    }

    @Test
    @DisplayName("TC-API-046: The list of claims matches the claim list schema")
    void claimListMatchesTheSchema() {
        Sale sale = openSale(5);
        claim(sale, newKey(), BUYER).then().statusCode(201);
        given().get("/api/events/{eventId}/claims", sale.eventId())
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/claim-list.json"));
    }

    @Test
    @DisplayName("TC-API-047: An error matches the error schema")
    void errorMatchesTheSchema() {
        given().get("/api/events/{id}", MISSING_ID)
                .then()
                .statusCode(404)
                .body(matchesJsonSchemaInClasspath("schemas/error.json"));
    }
}
