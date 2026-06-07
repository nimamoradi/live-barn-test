package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test12_Successful_Resume_Action {

    @Test
    public void testSuccessfulResumeAction() {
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
            .put("/api/orders/" + pause_id + "/resume")
            .then()
            .statusCode(200)
            .body("code", equalTo(0))
            .body("msg", equalTo("Order resumed"));
    }
}