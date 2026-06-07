package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test1_Valid_Order_Creation {

    @Test
    public void testValidOrderCreation() {
        RestAssured.baseURI = "http://localhost:9000";

        given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"California Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .body("code", equalTo(0))
            .body("msg", equalTo("Order created"))
            .body("order", notNullValue())
            .body("order.id", notNullValue())
            .body("order.statusId", notNullValue())
            .body("order.sushiId", notNullValue())
            .body("order.createdAt", notNullValue());
    }
}