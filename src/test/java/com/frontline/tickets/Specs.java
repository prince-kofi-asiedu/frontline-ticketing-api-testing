package com.frontline.tickets;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import org.springframework.http.HttpStatus;

final class Specs {

    private Specs() {}

    static RequestSpecification request(int port) {
        return new RequestSpecBuilder()
                .setPort(port)
                .setContentType(ContentType.JSON)
                .build();
    }

    static ResponseSpecification status(HttpStatus status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status.value())
                .build();
    }

    static ResponseSpecification error(HttpStatus status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status.value())
                .expectBody(matchesJsonSchemaInClasspath("schemas/error.json"))
                .expectBody("status", equalTo(status.value()))
                .build();
    }
}
