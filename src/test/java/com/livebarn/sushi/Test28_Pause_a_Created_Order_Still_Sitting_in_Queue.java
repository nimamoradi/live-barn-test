package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import java.util.List;
import java.util.Map;

public class Test28_Pause_a_Created_Order_Still_Sitting_in_Queue {

    @Test
    public void testPauseCreatedOrder() {
        RestAssured.baseURI = "http://localhost:9000";

        // Clear active orders
        clearAllOrders();

        // Fill capacities (3 chefs) with long orders
        given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Dragon Eye\"}").when().post("/api/orders").then().statusCode(201);
        given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Dragon Eye\"}").when().post("/api/orders").then().statusCode(201);
        given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Dragon Eye\"}").when().post("/api/orders").then().statusCode(201);

        // 4th order goes to "created" queue
        int queued_id = given()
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
            .put("/api/orders/" + queued_id + "/pause")
            .then()
            .body("code", not(equalTo(0)))
            .body("msg", anyOf(
                containsString("hasn't started"),
                containsString("not started"),
                containsString("queue"),
                containsString("created")
            ));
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