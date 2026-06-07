package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test26_Redundant_Resume_Actions {

    @Test
    public void testRedundantResumeActions() {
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

        given()
            .when()
            .put("/api/orders/" + order_id + "/pause")
            .then()
            .statusCode(200);

        given()
            .when()
            .put("/api/orders/" + order_id + "/resume")
            .then()
            .statusCode(200)
            .body("code", equalTo(0));

        given()
            .when()
            .put("/api/orders/" + order_id + "/resume")
            .then()
            .body("code", not(equalTo(0)))
            .body("msg", containsString("already in-progress"));
    }
}