package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;

public class Test13_Real_Time_timeSpent_Accumulation {

    @Test
    public void testRealTimeTimeSpentAccumulation() throws InterruptedException {
        RestAssured.baseURI = "http://localhost:9000";

        // Clear active orders
        clearAllOrders();

        int timed_id = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"Dragon Eye\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");

        Thread.sleep(5000);

        List<Map<String, Object>> inProgress = given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .extract()
            .path("in-progress");

        Long timeSpent = null;
        for (Map<String, Object> item : inProgress) {
            if (item.get("orderId") != null && ((Number) item.get("orderId")).intValue() == timed_id) {
                timeSpent = ((Number) item.get("timeSpent")).longValue();
                break;
            }
        }

        assertTrue(timeSpent != null, "Order should be in-progress");
        assertTrue(timeSpent >= 4 && timeSpent <= 6, "Expected timeSpent to be between 4 and 6, but was " + timeSpent);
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