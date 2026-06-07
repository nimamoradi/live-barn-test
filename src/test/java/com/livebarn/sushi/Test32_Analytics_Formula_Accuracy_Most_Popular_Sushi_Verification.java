package com.livebarn.sushi;

import org.junit.jupiter.api.Test;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import java.util.List;
import java.util.Map;

public class Test32_Analytics_Formula_Accuracy_Most_Popular_Sushi_Verification {

    @Test
    public void testAnalyticsFormulaAccuracy() {
        RestAssured.baseURI = "http://localhost:9000";

        // Clear active orders if any
        clearAllOrders();

        given().contentType(ContentType.JSON).body("{\"sushi_name\": \"California Roll\"}").when().post("/api/orders").then().statusCode(201);
        given().contentType(ContentType.JSON).body("{\"sushi_name\": \"California Roll\"}").when().post("/api/orders").then().statusCode(201);
        given().contentType(ContentType.JSON).body("{\"sushi_name\": \"California Roll\"}").when().post("/api/orders").then().statusCode(201);
        given().contentType(ContentType.JSON).body("{\"sushi_name\": \"Kamikaze Roll\"}").when().post("/api/orders").then().statusCode(201);

        given()
            .when()
            .get("/api/orders/analytics")
            .then()
            .statusCode(200)
            .body("mostPopularSushi", equalTo("California Roll"));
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