package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test21_Pause_a_Cancelled_Order {

    @Test
    public void testPauseCancelledOrder() {
        RestAssured.baseURI = "http://localhost:9000";

        int target_id = given()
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
            .delete("/api/orders/" + target_id)
            .then()
            .statusCode(200);

        given()
            .when()
            .put("/api/orders/" + target_id + "/pause")
            .then()
            .body("code", not(equalTo(0)))
            .body("msg", anyOf(
                containsString("cannot pause"),
                containsString("cancelled")
            ));
    }
}