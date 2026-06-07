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
import java.util.concurrent.TimeUnit;

public class Test16_Remaining_Time_Accuracy_Post_Resume {

    @Test
    public void testRemainingTimeAccuracyPostResume() throws InterruptedException {
        RestAssured.baseURI = "http://localhost:9000";

        // Clear active orders
        clearAllOrders();

        int freeze_id = given()
            .contentType(ContentType.JSON)
            .body("{\"sushi_name\": \"Kamikaze Roll\"}")
            .when()
            .post("/api/orders")
            .then()
            .statusCode(201)
            .extract()
            .path("order.id");

        TimeUnit.SECONDS.sleep(10);

        given()
            .when()
            .put("/api/orders/" + freeze_id + "/pause")
            .then()
            .statusCode(200);

        // Resume order
        given()
            .when()
            .put("/api/orders/" + freeze_id + "/resume")
            .then()
            .statusCode(200);

        TimeUnit.SECONDS.sleep(15);

        List<Map<String, Object>> inProgress = given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .extract()
            .path("in-progress");

        Long timeSpent1 = null;
        for (Map<String, Object> item : inProgress) {
            if (item.get("orderId") != null && ((Number) item.get("orderId")).intValue() == freeze_id) {
                timeSpent1 = ((Number) item.get("timeSpent")).longValue();
                break;
            }
        }

        assertTrue(timeSpent1 != null, "Order should be in-progress");
        assertTrue(timeSpent1 >= 23 && timeSpent1 <= 27, "Expected timeSpent to be around 25, but was " + timeSpent1);

        TimeUnit.SECONDS.sleep(17);

        List<Map<String, Object>> completed = given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .extract()
            .path("completed");

        Long timeSpent2 = null;
        for (Map<String, Object> item : completed) {
            if (item.get("orderId") != null && ((Number) item.get("orderId")).intValue() == freeze_id) {
                timeSpent2 = ((Number) item.get("timeSpent")).longValue();
                break;
            }
        }

        assertTrue(timeSpent2 != null, "Order should be completed");
        assertEquals(40L, timeSpent2.longValue());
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