package com.frontline.tickets;

import static io.restassured.RestAssured.given;

import io.restassured.response.Response;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.http.HttpStatus;

class NotFoundTest extends ApiTest {

    @ParameterizedTest(name = "{0}: {1} {2} for an event that does not exist")
    @CsvFileSource(resources = "/data/missing-event.csv", numLinesToSkip = 1)
    void eventThatDoesNotExist(String tcId, String method, String path) {
        Response response = given().request(method, path, MISSING_ID);
        assertError(response, HttpStatus.NOT_FOUND,
                TestData.message("message.event-not-found", MISSING_ID));
    }

    @ParameterizedTest(name = "{0}: {1} {2} that does not exist")
    @CsvFileSource(resources = "/data/missing-under-event.csv", numLinesToSkip = 1)
    void itemThatDoesNotExist(String tcId, String method, String path, String messageKey) {
        int eventId = createEvent(nextYear());
        Response response = given().request(method, path, eventId, MISSING_ID);
        assertError(response, HttpStatus.NOT_FOUND,
                TestData.message(messageKey, MISSING_ID, eventId));
    }
}
