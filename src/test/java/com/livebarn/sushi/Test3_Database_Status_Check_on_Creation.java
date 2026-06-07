package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

import java.util.HashMap;
import java.util.concurrent.TimeUnit;

public class Test3_Database_Status_Check_on_Creation {

    @Test
    public void testOrderMovesToInProgress() throws InterruptedException {
        RestAssured.baseURI = "http://localhost:9000";

        int target_id = given()
                .contentType(ContentType.JSON)
                .body("{\"sushi_name\": \"Dragon Eye\"}")
                .when()
                .post("/api/orders")
                .then()
                .statusCode(201)
                .extract()
                .path("order.id");

        // Wait for the chef to pick up the order
        TimeUnit.SECONDS.sleep(1);
        given()
                .header("Content-Type", "application/json")
                .when()
                .get("/api/orders/status", new HashMap<>())
                .then()
                .log().body() // Log the response body for debugging
                .statusCode(200)
                .body("in-progress", is(notNullValue()))
                .body("in-progress.orderId", hasItem(target_id));
    }
}