package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TicketTypeApiTest extends ApiTest {

    private static final String TYPES = "/api/events/{eventId}/ticket-types";
    private static final String TYPE = "/api/events/{eventId}/ticket-types/{id}";

    @Test
    @DisplayName("TC-API-021: Create a ticket type")
    void createATicketType() {
        int eventId = createEvent(nextYear());
        Response response = json().body(ticketTypeBody("VIP", "450.00", 20))
                .post(TYPES, eventId);
        response.then()
                .statusCode(201)
                .header("Location", endsWith("/ticket-types/" + response.path("id")))
                .body("id", notNullValue())
                .body("eventId", equalTo(eventId))
                .body("name", equalTo("VIP"))
                .body("price", equalTo(450.0f))
                .body("capacity", equalTo(20));
    }

    @Test
    @DisplayName("TC-API-022: Create a ticket type with no places")
    void createATicketTypeWithNoPlaces() {
        int eventId = createEvent(nextYear());
        Response response = json().body(ticketTypeBody("VIP", "450.00", 0))
                .post(TYPES, eventId);
        assertError(response, 400, "Invalid request");
        response.then().body("fields", hasKey("capacity"));
    }

    @Test
    @DisplayName("TC-API-023: List an event's ticket types")
    void listAnEventsTicketTypes() {
        int eventId = createEvent(nextYear());
        int typeId = createTicketType(eventId, 5);
        given().get(TYPES, eventId)
                .then()
                .statusCode(200)
                .body("id", hasItem(typeId));
    }

    @Test
    @DisplayName("TC-API-024: Read a ticket type")
    void readATicketType() {
        int eventId = createEvent(nextYear());
        int typeId = createTicketType(eventId, 5);
        given().get(TYPE, eventId, typeId)
                .then()
                .statusCode(200)
                .body("id", equalTo(typeId))
                .body("eventId", equalTo(eventId))
                .body("name", equalTo("General admission"))
                .body("price", equalTo(150.0f))
                .body("capacity", equalTo(5));
    }

    @Test
    @DisplayName("TC-API-025: Change a ticket type")
    void changeATicketType() {
        int eventId = createEvent(nextYear());
        int typeId = createTicketType(eventId, 5);
        json().body(ticketTypeBody("Early bird", "100.00", 50))
                .put(TYPE, eventId, typeId)
                .then()
                .statusCode(200)
                .body("id", equalTo(typeId))
                .body("name", equalTo("Early bird"))
                .body("price", equalTo(100.0f))
                .body("capacity", equalTo(50));
    }

    @Test
    @DisplayName("TC-API-026: Delete a ticket type")
    void deleteATicketType() {
        int eventId = createEvent(nextYear());
        int typeId = createTicketType(eventId, 5);
        given().delete(TYPE, eventId, typeId).then().statusCode(204);
        given().get(TYPE, eventId, typeId).then().statusCode(404);
    }

    @Test
    @DisplayName("TC-API-038: List ticket types for an event that does not exist")
    void listTicketTypesForAnEventThatDoesNotExist() {
        assertError(given().get(TYPES, MISSING_ID), 404, "Event 99999 not found");
    }

    @Test
    @DisplayName("TC-API-039: Read a ticket type that does not exist")
    void readATicketTypeThatDoesNotExist() {
        int eventId = createEvent(nextYear());
        assertError(given().get(TYPE, eventId, MISSING_ID),
                404, "Ticket type 99999 not found for event " + eventId);
    }

    @Test
    @DisplayName("TC-API-040: Change a ticket type that does not exist")
    void changeATicketTypeThatDoesNotExist() {
        int eventId = createEvent(nextYear());
        Response response = json().body(ticketTypeBody("VIP", "450.00", 20))
                .put(TYPE, eventId, MISSING_ID);
        assertError(response, 404, "Ticket type 99999 not found for event " + eventId);
    }

    @Test
    @DisplayName("TC-API-041: Delete a ticket type that does not exist")
    void deleteATicketTypeThatDoesNotExist() {
        int eventId = createEvent(nextYear());
        assertError(given().delete(TYPE, eventId, MISSING_ID),
                404, "Ticket type 99999 not found for event " + eventId);
    }
}
