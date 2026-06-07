package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import java.util.List;
import java.util.Map;

public class Test8_Chef_Interruption_On_Cancellation {

    @Test
    public void testChefInterruptionOnCancellation() throws InterruptedException {
        RestAssured.baseURI = "http://localhost:9000";

        // Clear active orders
        clearAllOrders();

        // Fill capacities (3 chefs) with long orders (Dragon Eye - 50 seconds)
        int id1 = given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Dragon Eye\"}").when().post("/api/orders").then().statusCode(201).extract().path("order.id");
        int id2 = given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Dragon Eye\"}").when().post("/api/orders").then().statusCode(201).extract().path("order.id");
        int id3 = given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Dragon Eye\"}").when().post("/api/orders").then().statusCode(201).extract().path("order.id");

        // 4th order goes to "created" queue
        int queued_id = given().contentType(ContentType.JSON).body("{\"sushi_name\": \"California Roll\"}").when().post("/api/orders").then().statusCode(201).extract().path("order.id");

        // Cancel one of the active orders
        given().when().delete("/api/orders/" + id1).then().statusCode(200);

        // Wait 1 second for tick scheduler to process
        Thread.sleep(1000);

        // Check if queued_id is now in-progress
        given()
            .when()
            .get("/api/orders/status")
            .then()
            .statusCode(200)
            .body("in-progress.orderId", hasItem(queued_id))
            .body("created.orderId", not(hasItem(queued_id)));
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