package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import java.util.List;
import java.util.Map;

public class Test17_High_Priority_Queue_Jump_for_Resumed_Orders {

    @Test
    public void testHighPriorityQueueJump() {
        RestAssured.baseURI = "http://localhost:9000";

        // Clear active orders
        clearAllOrders();

        // Step 1: Fill all 3 chefs with 3 long orders (Dragon Eye - 50 seconds)
        int id1 = given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Dragon Eye\"}").when().post("/api/orders").then().statusCode(201).extract().path("order.id");
        int id2 = given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Dragon Eye\"}").when().post("/api/orders").then().statusCode(201).extract().path("order.id");
        int id3 = given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Dragon Eye\"}").when().post("/api/orders").then().statusCode(201).extract().path("order.id");

        // Step 2 & 3: Place 4th and 5th orders
        int queued_id_1 = given().contentType(ContentType.JSON).body("{\"sushi_name\": \"California Roll\"}").when().post("/api/orders").then().statusCode(201).extract().path("order.id");
        int queued_id_2 = given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Kamikaze Roll\"}").when().post("/api/orders").then().statusCode(201).extract().path("order.id");

        // Step 4: Manually pause one of the active chef orders (say, id1)
        given().when().put("/api/orders/" + id1 + "/pause").then().statusCode(200);

        // Step 5: Resume id1
        given().when().put("/api/orders/" + id1 + "/resume").then().statusCode(200);

        // Step 6 & 7: Check status
        given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .body("in-progress.orderId", hasItem(id1))
            .body("created.orderId", hasItem(queued_id_1))
            .body("created.orderId", hasItem(queued_id_2));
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