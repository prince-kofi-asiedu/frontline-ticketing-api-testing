package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ResponseSchemaTest extends ApiTest {

    private static final int CAPACITY = TestData.number("ticket-type.capacity");

    @Test
    @DisplayName("TC-API-042: A new event matches the event schema")
    void newEventMatchesTheSchema() {
        given().body(eventBody(nextYear()))
                .post(Endpoints.EVENTS)
                .then()
                .spec(Specs.status(HttpStatus.CREATED))
                .body(matchesJsonSchemaInClasspath("schemas/event.json"));
    }

    @Test
    @DisplayName("TC-API-043: The list of events matches the event list schema")
    void eventListMatchesTheSchema() {
        createEvent(nextYear());
        given().get(Endpoints.EVENTS)
                .then()
                .spec(Specs.status(HttpStatus.OK))
                .body(matchesJsonSchemaInClasspath("schemas/event-list.json"));
    }

    @Test
    @DisplayName("TC-API-044: A ticket type matches the ticket type schema")
    void ticketTypeMatchesTheSchema() {
        Sale sale = openSale(CAPACITY);
        given().get(Endpoints.TICKET_TYPE, sale.eventId(), sale.ticketTypeId())
                .then()
                .spec(Specs.status(HttpStatus.OK))
                .body(matchesJsonSchemaInClasspath("schemas/ticket-type.json"));
    }

    @Test
    @DisplayName("TC-API-045: A new claim matches the claim schema")
    void newClaimMatchesTheSchema() {
        Sale sale = openSale(CAPACITY);
        claim(sale, newKey(), BUYER)
                .then()
                .spec(Specs.status(HttpStatus.CREATED))
                .body(matchesJsonSchemaInClasspath("schemas/claim.json"));
    }

    @Test
    @DisplayName("TC-API-046: The list of claims matches the claim list schema")
    void claimListMatchesTheSchema() {
        Sale sale = openSale(CAPACITY);
        claim(sale, newKey(), BUYER).then().spec(Specs.status(HttpStatus.CREATED));
        given().get(Endpoints.CLAIMS, sale.eventId())
                .then()
                .spec(Specs.status(HttpStatus.OK))
                .body(matchesJsonSchemaInClasspath("schemas/claim-list.json"));
    }

    @Test
    @DisplayName("TC-API-047: An error matches the error schema")
    void errorMatchesTheSchema() {
        given().get(Endpoints.EVENT, MISSING_ID)
                .then()
                .spec(Specs.status(HttpStatus.NOT_FOUND))
                .body(matchesJsonSchemaInClasspath("schemas/error.json"));
    }
}
