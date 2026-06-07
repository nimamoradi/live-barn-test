package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test4_Invalid_Order_Item_Non_Existent_Sushi {

    @Test
    public void testInvalidOrderItem() {
        RestAssured.baseURI = "http://localhost:9000";

        given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"Salad\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(anyOf(equalTo(400), equalTo(422)))
            .body("code", not(equalTo(0)))
            .body("msg", not(emptyOrNullString()));
    }
}