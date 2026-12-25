package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.response.Response;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.http.HttpStatus;

class EventApiTest extends ApiTest {

    private static final String NAME = TestData.text("event.name");
    private static final String VENUE = TestData.text("event.venue");

    @Test
    @DisplayName("TC-API-014: Create an event")
    void createAnEvent() {
        LocalDateTime startsAt = nextYear();
        Response response = given().body(eventBody(startsAt)).post(Endpoints.EVENTS);
        int eventId = response.path("id");
        response.then()
                .spec(Specs.event(HttpStatus.CREATED))
                .header("Location", endsWith(Endpoints.fill(Endpoints.EVENT, eventId)))
                .body("id", notNullValue())
                .body("name", equalTo(NAME))
                .body("venue", equalTo(VENUE))
                .body("startsAt", equalTo(startsAt.format(ISO_LOCAL_DATE_TIME)));
    }

    @ParameterizedTest(name = "{0}: {1} an invalid event. {3}",
            quoteTextArguments = false)
    @CsvFileSource(resources = "/data/invalid-events.csv", numLinesToSkip = 1)
    void sendAnInvalidEvent(String tcId, String method, String path, String scenario,
            String name, String venue, boolean hasStart, String field) {
        LocalDateTime startsAt = hasStart ? nextYear() : null;
        String filledPath = Endpoints.fill(path, createEvent(nextYear()));
        Response response = given().body(eventBody(name, venue, startsAt))
                .request(method, filledPath);
        assertError(response, HttpStatus.BAD_REQUEST, TestData.text("message.invalid-request"));
        response.then().body("fields", hasKey(field));
    }

    @Test
    @DisplayName("TC-API-016: List events")
    void listEvents() {
        int eventId = createEvent(nextYear());
        given().get(Endpoints.EVENTS)
                .then()
                .spec(Specs.plainList("schemas/event-list.json"))
                .body("id", hasItem(eventId));
    }

    @Test
    @DisplayName("TC-API-017: Read an event")
    void readAnEvent() {
        LocalDateTime startsAt = nextYear();
        int eventId = createEvent(startsAt);
        given().get(Endpoints.EVENT, eventId)
                .then()
                .spec(Specs.event(HttpStatus.OK))
                .body("id", equalTo(eventId))
                .body("name", equalTo(NAME))
                .body("venue", equalTo(VENUE))
                .body("startsAt", equalTo(startsAt.format(ISO_LOCAL_DATE_TIME)));
    }

    @Test
    @DisplayName("TC-API-019: Change an event")
    void changeAnEvent() {
        int eventId = createEvent(nextYear());
        String newName = TestData.text("event.updated.name");
        String newVenue = TestData.text("event.updated.venue");
        LocalDateTime newStart = nextYear().plusDays(7);
        given().body(eventBody(newName, newVenue, newStart))
                .put(Endpoints.EVENT, eventId)
                .then()
                .spec(Specs.event(HttpStatus.OK))
                .body("id", equalTo(eventId))
                .body("name", equalTo(newName))
                .body("venue", equalTo(newVenue))
                .body("startsAt", equalTo(newStart.format(ISO_LOCAL_DATE_TIME)));
    }

    @Test
    @DisplayName("TC-API-020: Delete an event")
    void deleteAnEvent() {
        int eventId = createEvent(nextYear());
        given().delete(Endpoints.EVENT, eventId)
                .then().spec(Specs.status(HttpStatus.NO_CONTENT));
        given().get(Endpoints.EVENT, eventId)
                .then().spec(Specs.error(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("TC-API-036: Change an event that does not exist")
    void changeAnEventThatDoesNotExist() {
        Response response = given().body(eventBody(nextYear()))
                .put(Endpoints.EVENT, MISSING_ID);
        assertError(response, HttpStatus.NOT_FOUND,
                TestData.message("message.event-not-found", MISSING_ID));
    }
}
