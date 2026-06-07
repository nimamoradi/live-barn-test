package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test11_Pause_Status_Update {

    @Test
    public void testPauseStatusUpdate() {
        RestAssured.baseURI = "http://localhost:9000";

        int pause_id = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"California Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");

        given()
            .when()
            .put("/api/orders/" + pause_id + "/pause")
            .then()
            .statusCode(200);

        given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .body("paused.orderId", hasItem(pause_id));
    }
}