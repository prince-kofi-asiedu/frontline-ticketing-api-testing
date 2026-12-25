package com.frontline.tickets;

import static io.restassured.RestAssured.given;

import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.http.HttpStatus;

class NotFoundTest extends ApiTest {

    private static final int CAPACITY = TestData.number("ticket-type.capacity");

    @ParameterizedTest(name = "{0}: {1} {2} for an event that does not exist",
            quoteTextArguments = false)
    @CsvFileSource(resources = "/data/missing-event.csv", numLinesToSkip = 1)
    void eventThatDoesNotExist(String tcId, String method, String path) {
        Response response = given().request(method, path, MISSING_ID);
        assertError(response, HttpStatus.NOT_FOUND,
                TestData.message("message.event-not-found", MISSING_ID));
    }

    @ParameterizedTest(name = "{0}: {1} {2} that does not exist",
            quoteTextArguments = false)
    @CsvFileSource(resources = "/data/missing-under-event.csv", numLinesToSkip = 1)
    void itemThatDoesNotExist(String tcId, String method, String path, String messageKey) {
        int eventId = createEvent(nextYear());
        Response response = given().request(method, path, eventId, MISSING_ID);
        assertError(response, HttpStatus.NOT_FOUND,
                TestData.message(messageKey, MISSING_ID, eventId));
    }

    @Test
    @DisplayName("TC-API-057: Create a ticket type for an event that does not exist")
    void ticketTypeForAnEventThatDoesNotExist() {
        Response response = given()
                .body(ticketTypeBody(TestData.text("ticket-type.name"),
                        TestData.text("ticket-type.price"), CAPACITY))
                .post(Endpoints.TICKET_TYPES, MISSING_ID);
        assertError(response, HttpStatus.NOT_FOUND,
                TestData.message("message.event-not-found", MISSING_ID));
    }

    @Test
    @DisplayName("TC-API-058: Read a ticket type through an event it does not belong to")
    void ticketTypeUnderAnotherEvent() {
        Sale sale = openSale(CAPACITY);
        int otherEventId = createEvent(nextYear());
        Response response = given()
                .get(Endpoints.TICKET_TYPE, otherEventId, sale.ticketTypeId());
        assertError(response, HttpStatus.NOT_FOUND, TestData.message(
                "message.ticket-type-not-found", sale.ticketTypeId(), otherEventId));
    }

    @Test
    @DisplayName("TC-API-059: Read a claim through an event it does not belong to")
    void claimUnderAnotherEvent() {
        int claimId = claimId(claim(openSale(CAPACITY), newKey(), BUYER));
        int otherEventId = createEvent(nextYear());
        Response response = given().get(Endpoints.CLAIM, otherEventId, claimId);
        assertError(response, HttpStatus.NOT_FOUND,
                TestData.message("message.claim-not-found", claimId, otherEventId));
    }
}
