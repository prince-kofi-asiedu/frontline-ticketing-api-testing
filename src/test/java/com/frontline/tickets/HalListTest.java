package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HalListTest extends ApiTest {

    private static final int CAPACITY = TestData.number("ticket-type.capacity");

    @Test
    @DisplayName("TC-API-060: List events as HAL")
    void listEventsAsHal() {
        int eventId = createEvent(nextYear());
        given().accept(Specs.HAL_JSON)
                .get(Endpoints.EVENTS)
                .then()
                .spec(Specs.halList("schemas/event-hal-list.json"))
                .body("_embedded.events.id", hasItem(eventId))
                .body("_links.self.href", endsWith(Endpoints.EVENTS));
    }

    @Test
    @DisplayName("TC-API-061: List an event's ticket types as HAL")
    void listTicketTypesAsHal() {
        Sale sale = openSale(CAPACITY);
        given().accept(Specs.HAL_JSON)
                .get(Endpoints.TICKET_TYPES, sale.eventId())
                .then()
                .spec(Specs.halList("schemas/ticket-type-hal-list.json"))
                .body("_embedded.ticket-types.id", hasItem(sale.ticketTypeId()))
                .body("_links.self.href",
                        endsWith(Endpoints.fill(Endpoints.TICKET_TYPES, sale.eventId())))
                .body("_links.event.href",
                        endsWith(Endpoints.fill(Endpoints.EVENT, sale.eventId())));
    }
}
