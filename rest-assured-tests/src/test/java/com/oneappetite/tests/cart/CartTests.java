package com.oneappetite.tests.cart;

import com.oneappetite.tests.base.BaseTest;
import com.oneappetite.tests.utils.Bootstrap;
import com.oneappetite.tests.utils.TestContext;
import com.oneappetite.tests.utils.TestData;
import com.oneappetite.tests.utils.XlsxDataReader;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.oneOf;

public class CartTests extends BaseTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        Bootstrap.ensureEmployee();
        Bootstrap.ensureMenuItem();
    }

    @Test(priority = 1, description = "POST /api/cart/add inserts the created menu item into the new employee's cart")
    public void addToCart_returnsOrderItem() {
        TestContext.requireEmployee();
        TestContext.requireMenuItem();

        // Add once.
        Response r = given().spec(spec())
                .body(TestData.cartAddPayload(TestContext.employeeId, TestContext.menuItemId, 1))
        .when()
                .post("/api/cart/add")
        .then()
                .statusCode(200)
                .body("orderItemId", notNullValue())
                .body("quantity",    greaterThanOrEqualTo(1))
                .extract().response();

        TestContext.orderItemId = r.path("orderItemId");
        System.out.println("[ctx] orderItemId = " + TestContext.orderItemId);

        // Add a second time so total quantity is >= 2 and reduce has something to remove.
        given().spec(spec())
                .body(TestData.cartAddPayload(TestContext.employeeId, TestContext.menuItemId, 1))
        .when()
                .post("/api/cart/add")
        .then()
                .statusCode(200)
                .body("quantity", greaterThanOrEqualTo(2));
    }

    @Test(priority = 2, dependsOnMethods = "addToCart_returnsOrderItem",
            description = "POST /api/cart/reduce/{orderItemId} decrements the cached cart line")
    public void reduceCart_returnsOk() {
        given().spec(spec())
        .when()
                .post("/api/cart/reduce/{orderItemId}", TestContext.orderItemId)
        .then()
                .statusCode(200);
    }

    @Test(priority = 3, dependsOnMethods = "addToCart_returnsOrderItem",
            description = "GET /api/cart/view/{userId} returns the active cart for the employee")
    public void viewCart_returnsCartWithCreatedItem() {
        given().spec(spec())
        .when()
                .get("/api/cart/view/{userId}", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("items.size()", greaterThanOrEqualTo(1));
    }

    @Test(priority = 4, dependsOnMethods = "addToCart_returnsOrderItem",
            description = "POST /api/cart/place/{userId} debits wallet, generates token, and we cache the orderId")
    public void placeOrder_returnsToken() {
        Response r = given().spec(spec())
        .when()
                .post("/api/cart/place/{userId}", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("orderId",     notNullValue())
                .body("tokenNumber", notNullValue())
                .body("status",      equalTo("PLACED"))
                .extract().response();

        TestContext.orderId = r.path("orderId");
        System.out.println("[ctx] orderId = " + TestContext.orderId);
    }

    @Test(priority = 5, dependsOnMethods = "placeOrder_returnsToken",
            description = "GET /api/cart/history/{userId} returns the placed order in the history")
    public void orderHistory_returnsPlacedOrder() {
        given().spec(spec())
        .when()
                .get("/api/cart/history/{userId}", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("size()",  greaterThanOrEqualTo(1))
                .body("orderId", org.hamcrest.Matchers.hasItem(TestContext.orderId));
    }

    /* ─────────────────────────────────────────────────────────────────────
       Negative / edge-case coverage.
       ───────────────────────────────────────────────────────────────────── */

    private static final int NON_EXISTENT_MENU_ITEM_ID  = XlsxDataReader.getInt("nonexistent.id");
    private static final int NON_EXISTENT_ORDER_ITEM_ID = XlsxDataReader.getInt("nonexistent.id");

    @Test(priority = 50, description = "POST /api/cart/add for an unknown menuItemId is rejected")
    public void addToCart_unknownMenuItem_returns404() {
        TestContext.requireEmployee();
        given().spec(spec())
                .body(TestData.cartAddPayload(TestContext.employeeId, NON_EXISTENT_MENU_ITEM_ID, 1))
        .when().post("/api/cart/add")
        .then().statusCode(oneOf(400, 404));
    }

    @Test(priority = 51, description = "POST /api/cart/add with quantity 0 is rejected")
    public void addToCart_zeroQuantity_returns400() {
        TestContext.requireEmployee();
        TestContext.requireMenuItem();
        given().spec(spec())
                .body(TestData.cartAddPayload(TestContext.employeeId, TestContext.menuItemId, 0))
        .when().post("/api/cart/add")
        .then().statusCode(400);
    }

    @Test(priority = 52, description = "POST /api/cart/reduce/{orderItemId} for an unknown line is rejected")
    public void reduceCart_unknownLine_returns404() {
        given().spec(spec())
        .when().post("/api/cart/reduce/{orderItemId}", NON_EXISTENT_ORDER_ITEM_ID)
        .then().statusCode(oneOf(400, 404));
    }
}
