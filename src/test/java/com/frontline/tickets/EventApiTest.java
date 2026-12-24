package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.notNullValue;

import io.restassured.response.Response;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EventApiTest extends ApiTest {

    @Test
    @DisplayName("TC-API-014: Create an event")
    void createAnEvent() {
        LocalDateTime startsAt = nextYear();
        Response response = json().body(eventBody("Highlife Night", startsAt))
                .post("/api/events");
        response.then()
                .statusCode(201)
                .header("Location", endsWith("/api/events/" + response.path("id")))
                .body("id", notNullValue())
                .body("name", equalTo("Highlife Night"))
                .body("venue", equalTo("Accra Arena"))
                .body("startsAt", equalTo(startsAt.toString()));
    }

    @Test
    @DisplayName("TC-API-015: Create an event without a name")
    void createAnEventWithoutAName() {
        Response response = json()
                .body(Map.of("venue", "Accra Arena", "startsAt", nextYear().toString()))
                .post("/api/events");
        assertError(response, 400, "Invalid request");
        response.then().body("fields", hasKey("name"));
    }

    @Test
    @DisplayName("TC-API-016: List events")
    void listEvents() {
        int eventId = createEvent(nextYear());
        given().get("/api/events")
                .then()
                .statusCode(200)
                .body("id", hasItem(eventId));
    }

    @Test
    @DisplayName("TC-API-017: Read an event")
    void readAnEvent() {
        LocalDateTime startsAt = nextYear();
        int eventId = createEvent(startsAt);
        given().get("/api/events/{id}", eventId)
                .then()
                .statusCode(200)
                .body("id", equalTo(eventId))
                .body("name", equalTo("Highlife Night"))
                .body("venue", equalTo("Accra Arena"))
                .body("startsAt", equalTo(startsAt.toString()));
    }

    @Test
    @DisplayName("TC-API-018: Read an event that does not exist")
    void readAnEventThatDoesNotExist() {
        assertError(given().get("/api/events/{id}", MISSING_ID),
                404, "Event 99999 not found");
    }

    @Test
    @DisplayName("TC-API-019: Change an event")
    void changeAnEvent() {
        int eventId = createEvent(nextYear());
        LocalDateTime newStart = nextYear().plusDays(7);
        json().body(Map.of("name", "Tech in Kumasi", "venue", "Kumasi City Hall",
                        "startsAt", newStart.toString()))
                .put("/api/events/{id}", eventId)
                .then()
                .statusCode(200)
                .body("id", equalTo(eventId))
                .body("name", equalTo("Tech in Kumasi"))
                .body("venue", equalTo("Kumasi City Hall"))
                .body("startsAt", equalTo(newStart.toString()));
    }

    @Test
    @DisplayName("TC-API-020: Delete an event")
    void deleteAnEvent() {
        int eventId = createEvent(nextYear());
        given().delete("/api/events/{id}", eventId).then().statusCode(204);
        given().get("/api/events/{id}", eventId).then().statusCode(404);
    }

    @Test
    @DisplayName("TC-API-036: Change an event that does not exist")
    void changeAnEventThatDoesNotExist() {
        Response response = json().body(eventBody("Highlife Night", nextYear()))
                .put("/api/events/{id}", MISSING_ID);
        assertError(response, 404, "Event 99999 not found");
    }

    @Test
    @DisplayName("TC-API-037: Delete an event that does not exist")
    void deleteAnEventThatDoesNotExist() {
        assertError(given().delete("/api/events/{id}", MISSING_ID),
                404, "Event 99999 not found");
    }
}
