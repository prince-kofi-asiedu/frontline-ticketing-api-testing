package com.frontline.tickets;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.restassured.response.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Proves that a sold-out ticket type refuses new claims. */
class SoldOutTest extends ApiTest {

    @Test
    @DisplayName("TC-API-006: Claim when the ticket type is sold out")
    void claimForASoldOutTicketTypeIsRefused() {
        Sale sale = openSale(1);
        claim(sale, newKey(), BUYER).then().statusCode(201);
        String message = "Ticket type " + sale.ticketTypeId()
                + " is sold out for event " + sale.eventId();
        assertError(claim(sale, newKey(), BUYER), 409, message);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-028: 10 buyers try to claim 5 places at the same moment")
    void buyersRacingForTheLastPlacesNeverOversell() throws Exception {
        Sale sale = openSale(5);
        List<Callable<Response>> buyers = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String buyerName = "Buyer " + i;
            buyers.add(() -> claim(sale, newKey(), buyerName));
        }
        List<Response> responses = sendAtTheSameTime(buyers);
        assertEquals(5, countStatus(responses, 201));
        assertEquals(5, countStatus(responses, 409));
        assertEquals(5, claimCount(sale.eventId()));
    }
}
