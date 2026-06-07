package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;

public class Test14_Automatic_Completion_Based_on_Time_Threshold {

    @Test
    public void testAutomaticCompletionBasedOnTimeThreshold() throws InterruptedException {
        RestAssured.baseURI = "http://localhost:9000";

        // Clear active orders
        clearAllOrders();

        int finish_id = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"California Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");

        Thread.sleep(31000);

        List<Map<String, Object>> completed = given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .extract()
            .path("completed");

        Long timeSpent = null;
        for (Map<String, Object> item : completed) {
            if (item.get("orderId") != null && ((Number) item.get("orderId")).intValue() == finish_id) {
                timeSpent = ((Number) item.get("timeSpent")).longValue();
                break;
            }
        }

        assertTrue(timeSpent != null, "Order should be completed");
        assertEquals(30L, timeSpent.longValue());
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