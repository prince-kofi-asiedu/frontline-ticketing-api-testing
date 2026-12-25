package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anEmptyMap;
import static org.hamcrest.Matchers.equalTo;

import io.restassured.response.Response;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.http.HttpStatus;

class InvalidInputTest extends ApiTest {

    private static final int CAPACITY = TestData.number("ticket-type.capacity");
    private static final String NOT_A_NUMBER = TestData.text("invalid.event.id");

    @ParameterizedTest(name = "{0}: {1} {2} with a body that is not JSON",
            quoteTextArguments = false)
    @CsvFileSource(resources = "/data/malformed-bodies.csv", numLinesToSkip = 1)
    void bodyThatIsNotJson(String tcId, String method, String path) {
        Sale sale = openSale(CAPACITY);
        Response response = given().header(KEY_HEADER, newKey())
                .body(TestData.text("malformed.body"))
                .request(method, Endpoints.fill(path, sale.eventId(), sale.ticketTypeId()));
        assertError(response, HttpStatus.BAD_REQUEST, TestData.text("message.unreadable-body"));
        response.then().body("fields", anEmptyMap());
    }

    @ParameterizedTest(name = "{0}: {1} {2} with an ID that is not a number",
            quoteTextArguments = false)
    @CsvFileSource(resources = "/data/non-numeric-ids.csv", numLinesToSkip = 1)
    void idThatIsNotANumber(String tcId, String method, String path, String field) {
        Sale sale = openSale(CAPACITY);
        String filledPath = path.endsWith("{id}")
                ? Endpoints.fill(path, sale.eventId(), NOT_A_NUMBER)
                : Endpoints.fill(path, NOT_A_NUMBER);
        Response response = given().request(method, filledPath);
        assertError(response, HttpStatus.BAD_REQUEST, TestData.text("message.invalid-request"));
        response.then().body("fields." + field,
                equalTo(TestData.text("message.invalid-value")));
    }
}
