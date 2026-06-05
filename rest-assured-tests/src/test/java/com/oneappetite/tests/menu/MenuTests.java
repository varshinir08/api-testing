package com.oneappetite.tests.menu;

import com.oneappetite.tests.base.BaseTest;
import com.oneappetite.tests.utils.Bootstrap;
import com.oneappetite.tests.utils.TestContext;
import com.oneappetite.tests.utils.TestData;
import com.oneappetite.tests.utils.XlsxDataReader;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.oneOf;

public class MenuTests extends BaseTest {

    private static final double INITIAL_PRICE = XlsxDataReader.getDouble("menu.item.price.initial");
    private static final double UPDATED_PRICE = XlsxDataReader.getDouble("menu.item.price.updated");
    private static final String ITEM_NAME     = XlsxDataReader.get("menu.item.name");
    private static final String ITEM_NAME_UPD = XlsxDataReader.get("menu.item.name.updated");

    @BeforeClass(alwaysRun = true)
    public void seed() {
        Bootstrap.ensureVendor();
    }

    @Test(priority = 1, description = "POST /menu/vendor/{vendorId} creates an item under the new vendor; we cache its id")
    public void createMenuItem_returnsCreated() {
        TestContext.requireVendor();

        Map<String, Object> payload = TestData.menuItemPayload(ITEM_NAME, INITIAL_PRICE);

        Response r = given().spec(spec())
                .body(payload)
        .when()
                .post("/menu/vendor/{vendorId}", TestContext.vendorId)
        .then()
                .statusCode(200)
                .body("itemName", equalTo(payload.get("itemName")))
                .body("itemId",   notNullValue())
                .body("price",    equalTo((float) INITIAL_PRICE))
                .extract().response();

        TestContext.menuItemId    = r.path("itemId");
        TestContext.menuItemPrice = INITIAL_PRICE;
        System.out.println("[ctx] menuItemId = " + TestContext.menuItemId);
    }

    @Test(priority = 2, dependsOnMethods = "createMenuItem_returnsCreated",
            description = "GET /menu/vendor/{vendorId} returns the menu and includes the new item")
    public void getMenu_returnsCreatedItem() {
        given().spec(spec())
        .when()
                .get("/menu/vendor/{vendorId}", TestContext.vendorId)
        .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(1))
                .body("find { it.itemId == " + TestContext.menuItemId + " }.itemName", equalTo(ITEM_NAME));
    }

    @Test(priority = 3, dependsOnMethods = "createMenuItem_returnsCreated",
            description = "PUT /menu/vendor/{vendorId}/item/{itemId} updates the cached item")
    public void updateMenuItem_returnsUpdated() {
        Map<String, Object> updated = TestData.menuItemPayload(ITEM_NAME_UPD, UPDATED_PRICE);

        given().spec(spec())
                .body(updated)
        .when()
                .put("/menu/vendor/{vendorId}/item/{itemId}", TestContext.vendorId, TestContext.menuItemId)
        .then()
                .statusCode(200)
                .body("itemName", equalTo(ITEM_NAME_UPD))
                .body("price",    equalTo((float) UPDATED_PRICE));

        TestContext.menuItemPrice = UPDATED_PRICE;
    }

    @Test(priority = 4, dependsOnMethods = "createMenuItem_returnsCreated",
            description = "PUT /menu/vendor/{vendorId}/item/{itemId}/stock toggles isInStock off then back on")
    public void toggleStock_returnsUpdated() {
        given().spec(spec())
                .queryParam("inStock", false)
        .when()
                .put("/menu/vendor/{vendorId}/item/{itemId}/stock", TestContext.vendorId, TestContext.menuItemId)
        .then()
                .statusCode(200)
                .body("isInStock", equalTo(false));

        given().spec(spec())
                .queryParam("inStock", true)
        .when()
                .put("/menu/vendor/{vendorId}/item/{itemId}/stock", TestContext.vendorId, TestContext.menuItemId)
        .then()
                .statusCode(200)
                .body("isInStock", equalTo(true));
    }

    /* ─────────────────────────────────────────────────────────────────────
       Negative / edge-case coverage.
       ───────────────────────────────────────────────────────────────────── */

    private static final int NON_EXISTENT_VENDOR_ID = XlsxDataReader.getInt("nonexistent.id");
    private static final int NON_EXISTENT_ITEM_ID   = XlsxDataReader.getInt("nonexistent.id");

    @Test(priority = 50, description = "POST /menu/vendor/{vendorId} for an unknown vendor is rejected")
    public void createMenuItem_unknownVendor_returns404() {
        given().spec(spec())
                .body(TestData.menuItemPayload(XlsxDataReader.get("menu.item.ghost.name"), XlsxDataReader.getDouble("menu.item.ghost.price")))
        .when().post("/menu/vendor/{vendorId}", NON_EXISTENT_VENDOR_ID)
        .then().statusCode(oneOf(400, 404));
    }

    @Test(priority = 51, description = "POST /menu/vendor/{vendorId} with a negative price is rejected")
    public void createMenuItem_negativePrice_returns400() {
        TestContext.requireVendor();
        given().spec(spec())
                .body(TestData.menuItemPayload(XlsxDataReader.get("menu.item.cheap.name"), XlsxDataReader.getDouble("menu.item.cheap.price")))
        .when().post("/menu/vendor/{vendorId}", TestContext.vendorId)
        .then().statusCode(400);
    }

    @Test(priority = 52, description = "PUT /menu/vendor/{vendorId}/item/{itemId} for an unknown itemId is rejected")
    public void updateMenuItem_unknownItem_returns404() {
        TestContext.requireVendor();
        given().spec(spec())
                .body(TestData.menuItemPayload(XlsxDataReader.get("menu.item.ghostUpdate.name"), XlsxDataReader.getDouble("menu.item.ghostUpdate.price")))
        .when().put("/menu/vendor/{vendorId}/item/{itemId}",
                TestContext.vendorId, NON_EXISTENT_ITEM_ID)
        .then().statusCode(oneOf(400, 404));
    }
}
