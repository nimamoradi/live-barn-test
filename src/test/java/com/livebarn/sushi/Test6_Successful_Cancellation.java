package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test6_Successful_Cancellation {

    @Test
    public void testSuccessfulCancellation() {
        RestAssured.baseURI = "http://localhost:9000";

        int cancel_id = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"California Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");
        System.out.println(System.getProperty("java.version"));
        given()
            .when()
            .delete("/api/orders/" + cancel_id)
            .then()
            .statusCode(200)
            .body("code", equalTo(0))
            .body("msg", equalTo("Order cancelled"));
    }
}