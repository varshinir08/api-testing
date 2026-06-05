package com.oneappetite.tests.utils;

import com.oneappetite.tests.base.BaseTest;
import io.restassured.response.Response;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;

/**
 * Idempotent seeders. Each method checks TestContext first and returns
 * immediately if the data it needs already exists; otherwise it creates
 * a fresh row through the live API. This lets any individual test class
 * run in isolation (e.g. from an IDE) without depending on AuthTests
 * having run earlier in the same JVM.
 */
public final class Bootstrap {

    private Bootstrap() {}

    /* ---------- Location ------------------------------------------------- */

    public static synchronized void ensureLocation() {
        if (TestContext.buildingId != null) return;

        // /api/v1/cities and /campuses currently return 500 on the deployed
        // backend, so try discovery first and fall back to known IDs from
        // config if either probe fails.
        Integer fallbackCity     = Integer.parseInt(ConfigManager.get("fallback.cityId",     "1"));
        Integer fallbackCampus   = Integer.parseInt(ConfigManager.get("fallback.campusId",   "1"));

        TestContext.cityId   = tryDiscoverFirstId("/api/v1/cities",                    "cityId",   fallbackCity);
        TestContext.campusId = tryDiscoverFirstId("/api/v1/campuses/city/" + TestContext.cityId, "campusId", fallbackCampus);

        // buildings — must succeed; we have direct evidence buildingId 1 + 2 exist.
        Response buildings = given().spec(BaseTest.jsonSpec())
                .when().get("/api/v1/buildings/{campusId}", TestContext.campusId)
                .then().statusCode(200).extract().response();

        List<Map<String, Object>> rows = buildings.jsonPath().getList("$");
        if (rows.isEmpty()) {
            throw new IllegalStateException(
                    "No buildings under campusId=" + TestContext.campusId + "; cannot bootstrap.");
        }
        TestContext.buildingId = (Integer) rows.get(0).get("buildingId");
        TestContext.secondaryBuildingId = rows.size() > 1
                ? (Integer) rows.get(1).get("buildingId")
                : TestContext.buildingId;

        System.out.println("[bootstrap] location: cityId=" + TestContext.cityId
                + " campusId=" + TestContext.campusId
                + " buildingId=" + TestContext.buildingId);
    }

    private static Integer tryDiscoverFirstId(String path, String field, Integer fallback) {
        try {
            Response r = given().spec(BaseTest.jsonSpec()).when().get(path);
            if (r.statusCode() == 200) {
                List<Map<String, Object>> rows = r.jsonPath().getList("$");
                if (!rows.isEmpty()) {
                    Object v = rows.get(0).get(field);
                    if (v instanceof Integer) return (Integer) v;
                }
            }
            System.out.println("[bootstrap] " + path + " returned " + r.statusCode()
                    + " — falling back to " + field + "=" + fallback);
        } catch (Exception e) {
            System.out.println("[bootstrap] " + path + " failed (" + e.getMessage()
                    + ") — falling back to " + field + "=" + fallback);
        }
        return fallback;
    }

    /* ---------- Users ---------------------------------------------------- */

    public static synchronized void ensureEmployee() {
        if (TestContext.employeeId != null) return;

        String email = TestData.uniqueEmail(XlsxDataReader.get("email.prefix.employee"));
        String phone = TestData.randomTenDigitPhone();

        Response r = given().spec(BaseTest.jsonSpec())
                .body(TestData.registerEmployeePayload(email, phone))
                .when().post("/api/auth/register")
                .then().statusCode(201).extract().response();

        TestContext.employeeId       = r.path("userId");
        TestContext.employeeEmail    = email;
        TestContext.employeePhone    = phone;
        TestContext.employeePassword = TestData.DEFAULT_PASSWORD;
        System.out.println("[bootstrap] employee: id=" + TestContext.employeeId + " email=" + email);
    }

    public static synchronized void ensureVendor() {
        if (TestContext.vendorId != null) return;
        ensureLocation();

        String email      = TestData.uniqueEmail(XlsxDataReader.get("email.prefix.vendor"));
        String phone      = TestData.randomTenDigitPhone();
        String vendorName = XlsxDataReader.get("vendor.name.prefix") + " " + UUID.randomUUID().toString().substring(0, 5);

        Response r = given().spec(BaseTest.jsonSpec())
                .body(TestData.registerVendorPayload(email, phone, TestContext.buildingId, vendorName))
                .when().post("/api/auth/register/vendor")
                .then().statusCode(201).extract().response();

        TestContext.vendorId       = r.path("userId");
        TestContext.vendorEmail    = email;
        TestContext.vendorPhone    = phone;
        TestContext.vendorPassword = TestData.DEFAULT_PASSWORD;
        TestContext.vendorName     = vendorName;
        System.out.println("[bootstrap] vendor: id=" + TestContext.vendorId + " email=" + email);
    }

    public static synchronized void ensureAdmin() {
        if (TestContext.adminId != null) return;

        String email = TestData.uniqueEmail(XlsxDataReader.get("email.prefix.admin"));
        String phone = TestData.randomTenDigitPhone();

        Response r = given().spec(BaseTest.jsonSpec())
                .body(TestData.registerAdminPayload(email, phone))
                .when().post("/api/auth/register")
                .then().statusCode(201).extract().response();

        TestContext.adminId       = r.path("userId");
        TestContext.adminEmail    = email;
        TestContext.adminPassword = TestData.DEFAULT_PASSWORD;
        System.out.println("[bootstrap] admin: id=" + TestContext.adminId + " email=" + email);
    }

    /* ---------- Menu ----------------------------------------------------- */

    public static synchronized void ensureMenuItem() {
        if (TestContext.menuItemId != null) return;
        ensureVendor();

        double price = XlsxDataReader.getDouble("menu.item.price.initial");
        Response r = given().spec(BaseTest.jsonSpec())
                .body(TestData.menuItemPayload(XlsxDataReader.get("menu.item.name"), price))
                .when().post("/menu/vendor/{vendorId}", TestContext.vendorId)
                .then().statusCode(200).extract().response();

        TestContext.menuItemId    = r.path("itemId");
        TestContext.menuItemPrice = price;
        System.out.println("[bootstrap] menuItem: id=" + TestContext.menuItemId);
    }

    /* ---------- Cart & Order -------------------------------------------- */

    public static synchronized void ensurePlacedOrder() {
        if (TestContext.orderId != null) return;
        ensureEmployee();
        ensureMenuItem();

        // add to cart (idempotent — re-adding the same item just increments)
        Response add = given().spec(BaseTest.jsonSpec())
                .body(TestData.cartAddPayload(TestContext.employeeId, TestContext.menuItemId, 1))
                .when().post("/api/cart/add")
                .then().statusCode(200).extract().response();
        TestContext.orderItemId = add.path("orderItemId");

        // place
        Response place = given().spec(BaseTest.jsonSpec())
                .when().post("/api/cart/place/{userId}", TestContext.employeeId)
                .then().statusCode(200).extract().response();
        TestContext.orderId = place.path("orderId");
        System.out.println("[bootstrap] orderId=" + TestContext.orderId);
    }

    /** Convenience: ensure at least one notification exists for the employee. */
    public static synchronized void ensureNotification() {
        ensureEmployee();
        given().spec(BaseTest.jsonSpec())
                .body(TestData.topUpPayload(
                        XlsxDataReader.getDouble("wallet.topup.bootstrap.amount"),
                        XlsxDataReader.get("wallet.topup.bootstrap.upiId")))
                .when().post("/api/wallet/{userId}/topup", TestContext.employeeId)
                .then().statusCode(200);
    }
}
