package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClaimApiTest extends ApiTest {

    private static final String CLAIMS = "/api/events/{eventId}/claims";
    private static final String KEY_REUSED =
            "This Idempotency-Key was already used with different details";

    /** Checks the fields every claim must have, and that the two private fields are absent. */
    private static void assertClaim(ValidatableResponse claim, Sale sale, String buyerName) {
        claim.body("id", notNullValue())
                .body("eventId", equalTo(sale.eventId()))
                .body("ticketTypeId", equalTo(sale.ticketTypeId()))
                .body("ticketTypeName", equalTo("General admission"))
                .body("price", equalTo(150.0f))
                .body("buyerName", equalTo(buyerName))
                .body("claimedAt", notNullValue())
                .body("buyerEmail", nullValue())
                .body("idempotencyKey", nullValue());
    }

    @Test
    @DisplayName("TC-API-001: Claim a ticket")
    void claimATicket() {
        Sale sale = openSale(2);
        Response response = claim(sale, newKey(), BUYER);
        response.then()
                .statusCode(201)
                .header("Location", endsWith(
                        "/api/events/" + sale.eventId() + "/claims/" + claimId(response)));
        assertClaim(response.then(), sale, BUYER);
    }

    @Test
    @DisplayName("TC-API-004: Use the same key with a different buyer")
    void sameKeyWithADifferentBuyerIsRefused() {
        Sale sale = openSale(2);
        String key = newKey();
        claim(sale, key, BUYER).then().statusCode(201);
        assertError(claim(sale, key, "Kofi Boateng"), 422, KEY_REUSED);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-005: Buy a second ticket with a new key")
    void newKeyBuysASecondTicket() {
        Sale sale = openSale(2);
        Response first = claim(sale, newKey(), BUYER);
        Response second = claim(sale, newKey(), BUYER);
        first.then().statusCode(201);
        second.then().statusCode(201);
        assertNotEquals(claimId(first), claimId(second));
        assertEquals(2, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-007: Claim for an event that has started")
    void claimForAnEventThatHasStartedIsRefused() {
        int eventId = createEvent(anHourAgo());
        int typeId = createTicketType(eventId, 5);
        assertError(claim(eventId, newKey(), typeId, BUYER), 409,
                "Event " + eventId + " has already started, so ticket sales are closed");
    }

    @Test
    @DisplayName("TC-API-008: Claim without a key")
    void claimWithoutAKeyIsRefused() {
        Sale sale = openSale(2);
        Response response = json().body(claimBody(sale.ticketTypeId(), BUYER))
                .post(CLAIMS, sale.eventId());
        assertError(response, 400, "Invalid request");
        response.then().body("fields.Idempotency-Key", equalTo("is required"));
    }

    @Test
    @DisplayName("TC-API-009: Claim with an empty body")
    void claimWithAnEmptyBodyIsRefused() {
        Sale sale = openSale(2);
        Response response = json().header(KEY_HEADER, newKey()).body(Map.of())
                .post(CLAIMS, sale.eventId());
        assertError(response, 400, "Invalid request");
        response.then()
                .body("fields", hasKey("ticketTypeId"))
                .body("fields", hasKey("buyerName"))
                .body("fields", hasKey("buyerEmail"));
    }

    @Test
    @DisplayName("TC-API-010: Claim for an event that does not exist")
    void claimForAnEventThatDoesNotExist() {
        assertError(claim(MISSING_ID, newKey(), 1, BUYER), 404, "Event 99999 not found");
    }

    @Test
    @DisplayName("TC-API-011: List an event's claims")
    void listAnEventsClaims() {
        Sale sale = openSale(2);
        int first = claimId(claim(sale, newKey(), BUYER));
        int second = claimId(claim(sale, newKey(), BUYER));
        given().get(CLAIMS, sale.eventId())
                .then()
                .statusCode(200)
                .body("_embedded.claims", hasSize(2))
                .body("_embedded.claims.id", hasItems(first, second));
    }

    @Test
    @DisplayName("TC-API-012: Read one claim")
    void readOneClaim() {
        Sale sale = openSale(2);
        int id = claimId(claim(sale, newKey(), BUYER));
        ValidatableResponse response = given().get(CLAIMS + "/{id}", sale.eventId(), id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id));
        assertClaim(response, sale, BUYER);
    }

    @Test
    @DisplayName("TC-API-013: Read a claim that does not exist")
    void readAClaimThatDoesNotExist() {
        int eventId = createEvent(nextYear());
        assertError(given().get(CLAIMS + "/{id}", eventId, MISSING_ID),
                404, "Claim 99999 not found for event " + eventId);
    }

    @Test
    @DisplayName("TC-API-029: Claim with a blank key")
    void claimWithABlankKeyIsRefused() {
        Response response = claim(openSale(2), "   ", BUYER);
        assertError(response, 400, "Invalid request");
        response.then().body("fields.Idempotency-Key", equalTo("must not be blank"));
    }

    @Test
    @DisplayName("TC-API-030: Claim a ticket type that does not exist")
    void claimATicketTypeThatDoesNotExist() {
        int eventId = createEvent(nextYear());
        assertError(claim(eventId, newKey(), MISSING_ID, BUYER),
                404, "Ticket type 99999 not found for event " + eventId);
    }

    @Test
    @DisplayName("TC-API-031: Use the same key for a different event")
    void sameKeyForADifferentEventIsRefused() {
        Sale sale = openSale(2);
        Sale other = openSale(2);
        String key = newKey();
        claim(sale, key, BUYER).then().statusCode(201);
        assertError(claim(other, key, BUYER), 422, KEY_REUSED);
        assertEquals(0, claimCount(other.eventId()));
    }

    @Test
    @DisplayName("TC-API-034: Claim with an event ID that is not a number")
    void claimWithAnEventIdThatIsNotANumber() {
        Response response = json().header(KEY_HEADER, newKey()).body(claimBody(1, BUYER))
                .post("/api/events/abc/claims");
        assertError(response, 400, "Invalid request");
        response.then().body("fields.eventId", equalTo("has an invalid value"));
    }

    @Test
    @DisplayName("TC-API-035: List claims for an event that does not exist")
    void listClaimsForAnEventThatDoesNotExist() {
        assertError(given().get(CLAIMS, MISSING_ID), 404, "Event 99999 not found");
    }
}
