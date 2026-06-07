package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test5_Missing_Payload_Empty_Body {

    @Test
    public void testMissingPayloadEmptyBody() {
        RestAssured.baseURI = "http://localhost:9000";

        given()
            .contentType(ContentType.JSON)
            .body("{}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(400)
            .body("code", not(equalTo(0)));
    }
}