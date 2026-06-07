package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class Test2_Order_ID_Increment {

    @Test
    public void testOrderIdIncrement() {
        RestAssured.baseURI = "http://localhost:9000";

        int id_1 = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"California Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");

        int id_2 = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"Kamikaze Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");

        assertTrue(id_2 > id_1);
    }
}