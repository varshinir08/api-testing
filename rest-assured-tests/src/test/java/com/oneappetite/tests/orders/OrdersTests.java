package com.oneappetite.tests.orders;

import com.oneappetite.tests.base.BaseTest;
import com.oneappetite.tests.utils.Bootstrap;
import com.oneappetite.tests.utils.TestContext;
import com.oneappetite.tests.utils.XlsxDataReader;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.oneOf;

public class OrdersTests extends BaseTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        Bootstrap.ensurePlacedOrder();
    }

    @Test(priority = 1, description = "GET /orders/vendor/{vendorId} lists the order our employee just placed")
    public void getVendorOrders_includesPlacedOrder() {
        TestContext.requireVendor();

        given().spec(spec())
        .when()
                .get("/orders/vendor/{vendorId}", TestContext.vendorId)
        .then()
                .statusCode(200)
                .body("size()",  greaterThanOrEqualTo(1))
                .body("orderId", hasItem(TestContext.orderId));
    }

    @Test(priority = 2, dependsOnMethods = "getVendorOrders_includesPlacedOrder",
            description = "PUT /orders/{orderId}/status moves the cached order along the workflow")
    public void updateOrderStatus_movesToPreparing() {
        String preparing = XlsxDataReader.get("order.status.preparing");
        given().spec(spec())
                .queryParam("status", preparing)
        .when()
                .put("/orders/{orderId}/status", TestContext.orderId)
        .then()
                .statusCode(200)
                .body("orderId", equalTo(TestContext.orderId))
                .body("status",  equalTo(preparing));
    }

    @Test(priority = 3, dependsOnMethods = "updateOrderStatus_movesToPreparing",
            description = "PUT /orders/{orderId}/status can advance to READY")
    public void updateOrderStatus_movesToReady() {
        String ready = XlsxDataReader.get("order.status.ready");
        given().spec(spec())
                .queryParam("status", ready)
        .when()
                .put("/orders/{orderId}/status", TestContext.orderId)
        .then()
                .statusCode(200)
                .body("status", equalTo(ready));
    }

    /* ─────────────────────────────────────────────────────────────────────
       Negative / edge-case coverage.
       ───────────────────────────────────────────────────────────────────── */

    private static final int NON_EXISTENT_ORDER_ID = XlsxDataReader.getInt("nonexistent.id");

    @Test(priority = 50, description = "PUT /orders/{orderId}/status for an unknown order is rejected")
    public void updateOrderStatus_unknownOrder_returns404() {
        given().spec(spec())
                .queryParam("status", XlsxDataReader.get("order.status.preparing"))
        .when().put("/orders/{orderId}/status", NON_EXISTENT_ORDER_ID)
        .then().statusCode(oneOf(400, 404));
    }

    @Test(priority = 51, dependsOnMethods = "updateOrderStatus_movesToReady",
            description = "PUT /orders/{orderId}/status with an invalid status value is rejected")
    public void updateOrderStatus_invalidStatus_returns400() {
        given().spec(spec())
                .queryParam("status", XlsxDataReader.get("order.status.invalid"))
        .when().put("/orders/{orderId}/status", TestContext.orderId)
        .then().statusCode(oneOf(400, 422));
    }
}
