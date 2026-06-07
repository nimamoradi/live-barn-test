package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import java.util.List;
import java.util.Map;

public class Test19_Time_to_Make_Metric_Verification {

    @Test
    public void testTimeToMakeMetricVerification() throws InterruptedException {
        RestAssured.baseURI = "http://localhost:9000";

        // Clear active orders
        clearAllOrders();

        int orderId = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"Kamikaze Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");

        Thread.sleep(38000);

        // Assert still in-progress
        given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .body("in-progress.orderId", hasItem(orderId));

        Thread.sleep(3000);

        // Assert completed
        given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .body("completed.orderId", hasItem(orderId));
    }

    private void clearAllOrders() {
        Map<?, ?> status = given().when().get("/api/orders/status").then().statusCode(200).extract().as(Map.class);
        for (String key : new String[]{"created", "in-progress", "paused"}) {
            List<?> list = (List<?>) status.get(key);
            if (list != null) {
                for (Object item : list) {
                    Map<?, ?> map = (Map<?, ?>) item;
                    Object id = map.get("orderId");
                    if (id != null) {
                        given().when().delete("/api/orders/" + id);
                    }
                }
            }
        }
    }
}