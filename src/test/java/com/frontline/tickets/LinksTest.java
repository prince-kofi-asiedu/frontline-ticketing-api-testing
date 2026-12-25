package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;

import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class LinksTest extends ApiTest {

    private static final String SELF = "self";
    private static final String EVENTS = "events";
    private static final String EVENT = "event";
    private static final String TICKET_TYPES = "ticket-types";
    private static final String CLAIM_TICKET = "claim-ticket";
    private static final int CAPACITY = TestData.number("ticket-type.capacity");
    private static final int LAST_PLACE = TestData.number("last-place.capacity");

    private static void assertLink(ValidatableResponse response, String rel, String path) {
        response.body("_links.'" + rel + "'.href", endsWith(path));
    }

    private static void assertNoLink(ValidatableResponse response, String rel) {
        response.body("_links", not(hasKey(rel)));
    }

    private static ValidatableResponse getEvent(int eventId) {
        return given().get(Endpoints.EVENT, eventId).then().spec(Specs.event(HttpStatus.OK));
    }

    private static ValidatableResponse getTicketType(Sale sale) {
        return given().get(Endpoints.TICKET_TYPE, sale.eventId(), sale.ticketTypeId())
                .then().spec(Specs.ticketType(HttpStatus.OK));
    }

    @Test
    @DisplayName("TC-API-048: An event on sale links to itself, the events, its ticket types "
            + "and claim-ticket")
    void eventOnSaleHasEveryLink() {
        Sale sale = openSale(CAPACITY);
        ValidatableResponse event = getEvent(sale.eventId());
        assertLink(event, SELF, Endpoints.fill(Endpoints.EVENT, sale.eventId()));
        assertLink(event, EVENTS, Endpoints.EVENTS);
        assertLink(event, TICKET_TYPES, Endpoints.fill(Endpoints.TICKET_TYPES, sale.eventId()));
        assertLink(event, CLAIM_TICKET, Endpoints.fill(Endpoints.CLAIMS, sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-049: A ticket type on sale links to itself, its event, the ticket "
            + "types and claim-ticket")
    void ticketTypeOnSaleHasEveryLink() {
        Sale sale = openSale(CAPACITY);
        ValidatableResponse ticketType = getTicketType(sale);
        assertLink(ticketType, SELF,
                Endpoints.fill(Endpoints.TICKET_TYPE, sale.eventId(), sale.ticketTypeId()));
        assertLink(ticketType, EVENT, Endpoints.fill(Endpoints.EVENT, sale.eventId()));
        assertLink(ticketType, TICKET_TYPES,
                Endpoints.fill(Endpoints.TICKET_TYPES, sale.eventId()));
        assertLink(ticketType, CLAIM_TICKET, Endpoints.fill(Endpoints.CLAIMS, sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-050: A claim on an open sale links to itself, claim-ticket and the "
            + "ticket types")
    void claimOnAnOpenSaleHasEveryLink() {
        Sale sale = openSale(CAPACITY);
        ValidatableResponse claim = claim(sale, newKey(), BUYER)
                .then().spec(Specs.claim(HttpStatus.CREATED));
        int claimId = claim.extract().path("id");
        assertLink(claim, SELF, Endpoints.fill(Endpoints.CLAIM, sale.eventId(), claimId));
        assertLink(claim, CLAIM_TICKET, Endpoints.fill(Endpoints.CLAIMS, sale.eventId()));
        assertLink(claim, TICKET_TYPES, Endpoints.fill(Endpoints.TICKET_TYPES, sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-051: After the last place is taken, nothing offers claim-ticket")
    void soldOutSaleDropsClaimTicket() {
        Sale sale = openSale(LAST_PLACE);
        int claimId = claimId(claim(sale, newKey(), BUYER));
        assertNoLink(getEvent(sale.eventId()), CLAIM_TICKET);
        assertNoLink(getTicketType(sale), CLAIM_TICKET);
        ValidatableResponse claim = given().get(Endpoints.CLAIM, sale.eventId(), claimId)
                .then().spec(Specs.claim(HttpStatus.OK));
        assertNoLink(claim, CLAIM_TICKET);
        assertNoLink(claim, TICKET_TYPES);
    }

    @Test
    @DisplayName("TC-API-052: Once the event has started, nothing offers claim-ticket")
    void startedEventDropsClaimTicket() {
        int eventId = createEvent(anHourAgo());
        Sale sale = new Sale(eventId, createTicketType(eventId, CAPACITY));
        assertNoLink(getEvent(eventId), CLAIM_TICKET);
        assertNoLink(getTicketType(sale), CLAIM_TICKET);
    }
}
