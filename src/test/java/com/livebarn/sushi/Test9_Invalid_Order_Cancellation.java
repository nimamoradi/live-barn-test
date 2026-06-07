package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test9_Invalid_Order_Cancellation {

    @Test
    public void testInvalidOrderCancellation() {
        RestAssured.baseURI = "http://localhost:9000";

        given()
            .when()
            .delete("/api/orders/99999")
            .then()
            .statusCode(404)
            .body("code", not(equalTo(0)))
            .body("msg", containsString("not found"));
    }
}