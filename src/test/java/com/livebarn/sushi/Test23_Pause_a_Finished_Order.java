package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test23_Pause_a_Finished_Order {

    @Test
    public void testPauseFinishedOrder() throws InterruptedException {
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

        Thread.sleep(32000);

        given()
            .when()
            .put("/api/orders/" + order_id + "/pause")
            .then()
            .body("code", not(equalTo(0)))
            .body("msg", anyOf(
                containsString("completed"),
                containsString("finished"),
                containsString("invalid state"),
                containsString("Invalid state")
            ));
    }
}