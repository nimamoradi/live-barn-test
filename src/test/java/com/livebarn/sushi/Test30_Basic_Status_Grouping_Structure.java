package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test30_Basic_Status_Grouping_Structure {

    @Test
    public void testBasicStatusGroupingStructure() {
        RestAssured.baseURI = "http://localhost:9000";

        given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .body("$", hasKey("in-progress"))
            .body("$", hasKey("created"))
            .body("$", hasKey("paused"))
            .body("$", hasKey("cancelled"))
            .body("$", hasKey("completed"));
    }
}