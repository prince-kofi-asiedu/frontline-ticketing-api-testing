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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.http.HttpStatus;

class TicketTypeApiTest extends ApiTest {

    private static final int CAPACITY = TestData.number("ticket-type.capacity");

    @Test
    @DisplayName("TC-API-021: Create a ticket type")
    void createATicketType() {
        int eventId = createEvent(nextYear());
        Response response = given()
                .body(ticketTypeBody(TestData.text("vip.name"), TestData.text("vip.price"),
                        TestData.number("vip.capacity")))
                .post(Endpoints.TICKET_TYPES, eventId);
        int typeId = response.path("id");
        response.then()
                .spec(Specs.ticketType(HttpStatus.CREATED))
                .header("Location",
                        endsWith(Endpoints.fill(Endpoints.TICKET_TYPE, eventId, typeId)))
                .body("id", notNullValue())
                .body("eventId", equalTo(eventId))
                .body("name", equalTo(TestData.text("vip.name")))
                .body("price", equalTo(TestData.price("vip.price")))
                .body("capacity", equalTo(TestData.number("vip.capacity")));
    }

    @ParameterizedTest(name = "{0}: {1} an invalid ticket type. {3}",
            quoteTextArguments = false)
    @CsvFileSource(resources = "/data/invalid-ticket-types.csv", numLinesToSkip = 1)
    void sendAnInvalidTicketType(String tcId, String method, String path, String scenario,
            String name, String price, Integer capacity, String field) {
        Sale sale = openSale(CAPACITY);
        String filledPath = Endpoints.fill(path, sale.eventId(), sale.ticketTypeId());
        Response response = given().body(ticketTypeBody(name, price, capacity))
                .request(method, filledPath);
        assertError(response, HttpStatus.BAD_REQUEST, TestData.text("message.invalid-request"));
        response.then().body("fields", hasKey(field));
    }

    @Test
    @DisplayName("TC-API-023: List an event's ticket types")
    void listAnEventsTicketTypes() {
        int eventId = createEvent(nextYear());
        int typeId = createTicketType(eventId, CAPACITY);
        given().get(Endpoints.TICKET_TYPES, eventId)
                .then()
                .spec(Specs.plainList("schemas/ticket-type-list.json"))
                .body("id", hasItem(typeId));
    }

    @Test
    @DisplayName("TC-API-024: Read a ticket type")
    void readATicketType() {
        int eventId = createEvent(nextYear());
        int typeId = createTicketType(eventId, CAPACITY);
        given().get(Endpoints.TICKET_TYPE, eventId, typeId)
                .then()
                .spec(Specs.ticketType(HttpStatus.OK))
                .body("id", equalTo(typeId))
                .body("eventId", equalTo(eventId))
                .body("name", equalTo(TestData.text("ticket-type.name")))
                .body("price", equalTo(TestData.price("ticket-type.price")))
                .body("capacity", equalTo(CAPACITY));
    }

    @Test
    @DisplayName("TC-API-025: Change a ticket type")
    void changeATicketType() {
        int eventId = createEvent(nextYear());
        int typeId = createTicketType(eventId, CAPACITY);
        given().body(ticketTypeBody(TestData.text("ticket-type.updated.name"),
                        TestData.text("ticket-type.updated.price"),
                        TestData.number("ticket-type.updated.capacity")))
                .put(Endpoints.TICKET_TYPE, eventId, typeId)
                .then()
                .spec(Specs.ticketType(HttpStatus.OK))
                .body("id", equalTo(typeId))
                .body("name", equalTo(TestData.text("ticket-type.updated.name")))
                .body("price", equalTo(TestData.price("ticket-type.updated.price")))
                .body("capacity", equalTo(TestData.number("ticket-type.updated.capacity")));
    }

    @Test
    @DisplayName("TC-API-026: Delete a ticket type")
    void deleteATicketType() {
        int eventId = createEvent(nextYear());
        int typeId = createTicketType(eventId, CAPACITY);
        given().delete(Endpoints.TICKET_TYPE, eventId, typeId)
                .then().spec(Specs.status(HttpStatus.NO_CONTENT));
        given().get(Endpoints.TICKET_TYPE, eventId, typeId)
                .then().spec(Specs.error(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("TC-API-040: Change a ticket type that does not exist")
    void changeATicketTypeThatDoesNotExist() {
        int eventId = createEvent(nextYear());
        Response response = given()
                .body(ticketTypeBody(TestData.text("ticket-type.name"),
                        TestData.text("ticket-type.price"), CAPACITY))
                .put(Endpoints.TICKET_TYPE, eventId, MISSING_ID);
        assertError(response, HttpStatus.NOT_FOUND,
                TestData.message("message.ticket-type-not-found", MISSING_ID, eventId));
    }
}
