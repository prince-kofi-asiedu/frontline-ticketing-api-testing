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
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;

class ClaimApiTest extends ApiTest {

    private static final int CAPACITY = TestData.number("ticket-type.capacity");
    private static final String INVALID_REQUEST = TestData.text("message.invalid-request");
    private static final String KEY_REUSED = TestData.text("message.key-reused");

    private static void assertClaim(ValidatableResponse claim, Sale sale, String buyerName) {
        claim.body("id", notNullValue())
                .body("eventId", equalTo(sale.eventId()))
                .body("ticketTypeId", equalTo(sale.ticketTypeId()))
                .body("ticketTypeName", equalTo(TestData.text("ticket-type.name")))
                .body("price", equalTo(TestData.price("ticket-type.price")))
                .body("buyerName", equalTo(buyerName))
                .body("claimedAt", notNullValue())
                .body("buyerEmail", nullValue())
                .body("idempotencyKey", nullValue());
    }

    @Test
    @DisplayName("TC-API-001: Claim a ticket")
    void claimATicket() {
        Sale sale = openSale(CAPACITY);
        Response response = claim(sale, newKey(), BUYER);
        response.then()
                .spec(Specs.claim(HttpStatus.CREATED))
                .header("Location", endsWith(
                        Endpoints.fill(Endpoints.CLAIM, sale.eventId(), claimId(response))));
        assertClaim(response.then(), sale, BUYER);
    }

    @Test
    @DisplayName("TC-API-004: Use the same key with a different buyer")
    void sameKeyWithADifferentBuyerIsRefused() {
        Sale sale = openSale(CAPACITY);
        String key = newKey();
        claim(sale, key, BUYER).then().spec(Specs.claim(HttpStatus.CREATED));
        Response response = claim(sale, key, TestData.text("other-buyer.name"));
        assertError(response, HttpStatus.UNPROCESSABLE_CONTENT, KEY_REUSED);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-005: Buy a second ticket with a new key")
    void newKeyBuysASecondTicket() {
        Sale sale = openSale(CAPACITY);
        Response first = claim(sale, newKey(), BUYER);
        Response second = claim(sale, newKey(), BUYER);
        first.then().spec(Specs.claim(HttpStatus.CREATED));
        second.then().spec(Specs.claim(HttpStatus.CREATED));
        assertNotEquals(claimId(first), claimId(second));
        assertEquals(2, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-007: Claim for an event that has started")
    void claimForAnEventThatHasStartedIsRefused() {
        int eventId = createEvent(anHourAgo());
        int typeId = createTicketType(eventId, CAPACITY);
        assertError(claim(eventId, newKey(), typeId, BUYER), HttpStatus.CONFLICT,
                TestData.message("message.event-started", eventId));
    }

    /** An empty key cell means the request has no Idempotency-Key header at all. */
    @ParameterizedTest(name = "{0}: Claim with the key [{1}]",
            quoteTextArguments = false)
    @CsvSource(value = {
        "TC-API-008,,message.key-required",
        "TC-API-029,'   ',message.key-blank"
    }, ignoreLeadingAndTrailingWhitespace = false)
    void claimWithAMissingOrBlankKeyIsRefused(String tcId, String key, String messageKey) {
        Sale sale = openSale(CAPACITY);
        RequestSpecification request = given()
                .body(claimBody(sale.ticketTypeId(), BUYER, EMAIL));
        if (key != null) {
            request.header(KEY_HEADER, key);
        }
        Response response = request.post(Endpoints.CLAIMS, sale.eventId());
        assertError(response, HttpStatus.BAD_REQUEST, INVALID_REQUEST);
        response.then().body("fields." + KEY_HEADER, equalTo(TestData.text(messageKey)));
    }

    @ParameterizedTest(name = "{0}: Claim with a wrong body. {1}",
            quoteTextArguments = false)
    @CsvFileSource(resources = "/data/invalid-claims.csv", numLinesToSkip = 1)
    void claimWithAWrongBodyIsRefused(String tcId, String scenario, Integer ticketTypeId,
            String buyerName, String buyerEmail, String fields) {
        Sale sale = openSale(CAPACITY);
        Response response = given().header(KEY_HEADER, newKey())
                .body(claimBody(ticketTypeId, buyerName, buyerEmail))
                .post(Endpoints.CLAIMS, sale.eventId());
        assertError(response, HttpStatus.BAD_REQUEST, INVALID_REQUEST);
        for (String field : fields.split(";")) {
            response.then().body("fields", hasKey(field));
        }
    }

    @Test
    @DisplayName("TC-API-010: Claim for an event that does not exist")
    void claimForAnEventThatDoesNotExist() {
        assertError(claim(MISSING_ID, newKey(), MISSING_ID, BUYER), HttpStatus.NOT_FOUND,
                TestData.message("message.event-not-found", MISSING_ID));
    }

    @Test
    @DisplayName("TC-API-011: List an event's claims")
    void listAnEventsClaims() {
        Sale sale = openSale(CAPACITY);
        int first = claimId(claim(sale, newKey(), BUYER));
        int second = claimId(claim(sale, newKey(), BUYER));
        given().get(Endpoints.CLAIMS, sale.eventId())
                .then()
                .spec(Specs.halList("schemas/claim-list.json"))
                .body("_embedded.claims", hasSize(2))
                .body("_embedded.claims.id", hasItems(first, second));
    }

    @Test
    @DisplayName("TC-API-012: Read one claim")
    void readOneClaim() {
        Sale sale = openSale(CAPACITY);
        int id = claimId(claim(sale, newKey(), BUYER));
        ValidatableResponse response = given().get(Endpoints.CLAIM, sale.eventId(), id)
                .then()
                .spec(Specs.claim(HttpStatus.OK))
                .body("id", equalTo(id));
        assertClaim(response, sale, BUYER);
    }

    @Test
    @DisplayName("TC-API-030: Claim a ticket type that does not exist")
    void claimATicketTypeThatDoesNotExist() {
        int eventId = createEvent(nextYear());
        assertError(claim(eventId, newKey(), MISSING_ID, BUYER), HttpStatus.NOT_FOUND,
                TestData.message("message.ticket-type-not-found", MISSING_ID, eventId));
    }

    @Test
    @DisplayName("TC-API-031: Use the same key for a different event")
    void sameKeyForADifferentEventIsRefused() {
        Sale sale = openSale(CAPACITY);
        Sale other = openSale(CAPACITY);
        String key = newKey();
        claim(sale, key, BUYER).then().spec(Specs.claim(HttpStatus.CREATED));
        assertError(claim(other, key, BUYER), HttpStatus.UNPROCESSABLE_CONTENT, KEY_REUSED);
        assertEquals(0, claimCount(other.eventId()));
    }

    @Test
    @DisplayName("TC-API-062: Use the same key with a different ticket type")
    void sameKeyWithADifferentTicketTypeIsRefused() {
        Sale sale = openSale(CAPACITY);
        int otherTypeId = createTicketType(sale.eventId(), CAPACITY);
        String key = newKey();
        claim(sale, key, BUYER).then().spec(Specs.claim(HttpStatus.CREATED));
        Response response = claim(sale.eventId(), key, otherTypeId, BUYER);
        assertError(response, HttpStatus.UNPROCESSABLE_CONTENT, KEY_REUSED);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-063: Use the same key with a different email")
    void sameKeyWithADifferentEmailIsRefused() {
        Sale sale = openSale(CAPACITY);
        String key = newKey();
        claim(sale, key, BUYER).then().spec(Specs.claim(HttpStatus.CREATED));
        Response response = given().header(KEY_HEADER, key)
                .body(claimBody(sale.ticketTypeId(), BUYER, TestData.text("other-buyer.email")))
                .post(Endpoints.CLAIMS, sale.eventId());
        assertError(response, HttpStatus.UNPROCESSABLE_CONTENT, KEY_REUSED);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-034: Claim with an event ID that is not a number")
    void claimWithAnEventIdThatIsNotANumber() {
        Response response = given().header(KEY_HEADER, newKey())
                .body(claimBody(MISSING_ID, BUYER, EMAIL))
                .post(Endpoints.CLAIMS, TestData.text("invalid.event.id"));
        assertError(response, HttpStatus.BAD_REQUEST, INVALID_REQUEST);
        response.then().body("fields.eventId", equalTo(TestData.text("message.invalid-value")));
    }
}
