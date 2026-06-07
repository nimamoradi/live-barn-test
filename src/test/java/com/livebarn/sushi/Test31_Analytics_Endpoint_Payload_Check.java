package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Test31_Analytics_Endpoint_Payload_Check {

    @Test
    public void testAnalyticsEndpointPayloadCheck() {
        RestAssured.baseURI = "http://localhost:9000";

        given()
            .when()
            .get("/api/orders/analytics")
            .then()
            .statusCode(200)
            .body("averageWaitTime", notNullValue())
            .body("averageMakeTime", notNullValue())
            .body("chefUtilization", notNullValue())
            .body("mostPopularSushi", notNullValue())
            .body("ordersByHour", notNullValue())
            .body("code", equalTo(0));
    }
}