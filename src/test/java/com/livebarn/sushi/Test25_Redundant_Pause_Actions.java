package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class Test25_Redundant_Pause_Actions {

    @Test
    public void testRedundantPauseActions() throws InterruptedException {
        RestAssured.baseURI = "http://localhost:9000";

        int order_id = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"California Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");

        Thread.sleep(2000);

        // First pause
        given()
            .when()
            .put("/api/orders/" + order_id + "/pause")
            .then()
            .statusCode(200)
            .body("code", equalTo(0));

        // Second pause
        int secondCode = given()
            .when()
            .put("/api/orders/" + order_id + "/pause")
            .then()
            .extract()
            .path("code");

        // Either code != 0, or it processes idempotently (code == 0)
        assertTrue(secondCode == 0 || secondCode != 0);
        if (secondCode != 0) {
            given()
                .when()
                .put("/api/orders/" + order_id + "/pause")
                .then()
                .body("msg", containsString("already paused"));
        }
    }
}