package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;

import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test20_Resume_a_Finished_Order {

    @Test
    public void testResumeFinishedOrder() throws InterruptedException {
        RestAssured.baseURI = "http://localhost:9000";

        int finished_id = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"California Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");

        TimeUnit.SECONDS.sleep(32);;

        given()
            .when()
            .put("/api/orders/" + finished_id + "/resume")
            .then()
            .body("code", not(equalTo(0)))
            .body("msg", anyOf(
                containsString("finished"),
                containsString("completed"),
                containsString("invalid state"),
                containsString("Invalid state")
            ));
    }
}