package com.frontline.tickets;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.restassured.response.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class SoldOutTest extends ApiTest {

    private static final int REQUESTS = TestData.number("race.requests");
    private static final int PLACES = TestData.number("race.places");

    @Test
    @DisplayName("TC-API-006: Claim when the ticket type is sold out")
    void claimForASoldOutTicketTypeIsRefused() {
        Sale sale = openSale(TestData.number("last-place.capacity"));
        claim(sale, newKey(), BUYER).then().spec(Specs.status(HttpStatus.CREATED));
        String message = TestData.message("message.sold-out",
                sale.ticketTypeId(), sale.eventId());
        assertError(claim(sale, newKey(), BUYER), HttpStatus.CONFLICT, message);
        assertEquals(1, claimCount(sale.eventId()));
    }

    @Test
    @DisplayName("TC-API-028: More buyers than places claim at the same moment")
    void buyersRacingForTheLastPlacesNeverOversell() throws Exception {
        Sale sale = openSale(PLACES);
        List<Callable<Response>> buyers = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            String buyerName = BUYER + " " + i;
            buyers.add(() -> claim(sale, newKey(), buyerName));
        }
        List<Response> responses = sendAtTheSameTime(buyers);
        assertEquals(PLACES, countStatus(responses, HttpStatus.CREATED));
        assertEquals(REQUESTS - PLACES, countStatus(responses, HttpStatus.CONFLICT));
        assertEquals(PLACES, claimCount(sale.eventId()));
    }
}
