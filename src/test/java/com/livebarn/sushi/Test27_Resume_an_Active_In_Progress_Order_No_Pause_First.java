package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test27_Resume_an_Active_In_Progress_Order_No_Pause_First {

    @Test
    public void testResumeActiveInProgressOrder() {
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

        // Assert in-progress
        given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .body("in-progress.orderId", hasItem(order_id));

        given()
            .when()
            .put("/api/orders/" + order_id + "/resume")
            .then()
            .body("code", not(equalTo(0)));
    }
}