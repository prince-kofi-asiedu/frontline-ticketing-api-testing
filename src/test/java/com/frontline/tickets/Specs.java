package com.frontline.tickets;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.springframework.http.HttpStatus;

final class Specs {

    static final String HAL_JSON = "application/hal+json";

    private Specs() {}

    static RequestSpecification request(int port) {
        return new RequestSpecBuilder()
                .setPort(port)
                .setContentType(ContentType.JSON)
                .addFilter(new AllureRestAssured())
                .build();
    }

    static ResponseSpecification status(HttpStatus status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status.value())
                .build();
    }

    static ResponseSpecification event(HttpStatus status) {
        return resource(status, "schemas/event.json");
    }

    static ResponseSpecification ticketType(HttpStatus status) {
        return resource(status, "schemas/ticket-type.json");
    }

    static ResponseSpecification claim(HttpStatus status) {
        return resource(status, "schemas/claim.json");
    }

    static ResponseSpecification plainList(String schema) {
        return body(HttpStatus.OK, ContentType.JSON.toString(), schema);
    }

    static ResponseSpecification halList(String schema) {
        return body(HttpStatus.OK, HAL_JSON, schema);
    }

    static ResponseSpecification error(HttpStatus status) {
        return new ResponseSpecBuilder()
                .addResponseSpecification(body(status, ContentType.JSON.toString(),
                        "schemas/error.json"))
                .expectBody("status", equalTo(status.value()))
                .build();
    }

    private static ResponseSpecification resource(HttpStatus status, String schema) {
        return new ResponseSpecBuilder()
                .addResponseSpecification(body(status, HAL_JSON, schema))
                .expectBody(matchesJsonSchemaInClasspath("schemas/links.json"))
                .build();
    }

    private static ResponseSpecification body(HttpStatus status, String contentType,
            String schema) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status.value())
                .expectContentType(contentType)
                .expectBody(matchesJsonSchemaInClasspath(schema))
                .build();
    }
}
