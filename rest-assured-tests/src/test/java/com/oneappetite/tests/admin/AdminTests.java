package com.oneappetite.tests.admin;

import com.oneappetite.tests.base.BaseTest;
import com.oneappetite.tests.utils.Bootstrap;
import com.oneappetite.tests.utils.TestContext;
import com.oneappetite.tests.utils.XlsxDataReader;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.oneOf;

public class AdminTests extends BaseTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        Bootstrap.ensureEmployee();
        Bootstrap.ensureVendor();
        Bootstrap.ensureAdmin();
    }

    @Test(priority = 1, description = "GET /api/admin/users requires X-User-Id and lists every account we created")
    public void getAllUsers_asAdmin_includesCreatedAccounts() {
        TestContext.requireAdmin();

        given().spec(spec())
                .header("X-User-Id", TestContext.adminId)
        .when()
                .get("/api/admin/users")
        .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(3))
                .body("userId", hasItem(TestContext.employeeId))
                .body("userId", hasItem(TestContext.vendorId))
                .body("userId", hasItem(TestContext.adminId));
    }

    @Test(priority = 2, description = "GET /api/admin/users without X-User-Id is rejected")
    public void getAllUsers_missingHeader_returns4xx() {
        given().spec(spec())
        .when()
                .get("/api/admin/users")
        .then()
                .statusCode(oneOf(400, 401, 403));
    }

    @Test(priority = 3, dependsOnMethods = "getAllUsers_asAdmin_includesCreatedAccounts",
            description = "PUT /api/admin/users/{userId}/toggle-status flips isActive on the new vendor and we toggle it back")
    public void toggleVendorStatus_roundTrip() {
        Boolean firstFlip = given().spec(spec())
                .header("X-User-Id", TestContext.adminId)
        .when()
                .put("/api/admin/users/{userId}/toggle-status", TestContext.vendorId)
        .then()
                .statusCode(200)
                .extract().jsonPath().getBoolean("isActive");

        Boolean secondFlip = given().spec(spec())
                .header("X-User-Id", TestContext.adminId)
        .when()
                .put("/api/admin/users/{userId}/toggle-status", TestContext.vendorId)
        .then()
                .statusCode(200)
                .extract().jsonPath().getBoolean("isActive");

        org.testng.Assert.assertNotEquals(firstFlip, secondFlip,
                "Two toggles should yield two different isActive values");
    }

    @Test(priority = 4, description = "PUT /api/admin/users/{adminId}/toggle-status on the caller itself is blocked")
    public void toggleUserStatus_self_isBlocked() {
        TestContext.requireAdmin();

        given().spec(spec())
                .header("X-User-Id", TestContext.adminId)
        .when()
                .put("/api/admin/users/{userId}/toggle-status", TestContext.adminId)
        .then()
                .statusCode(oneOf(400, 401, 403, 409));
    }

    /* ─────────────────────────────────────────────────────────────────────
       Negative / edge-case coverage.
       ───────────────────────────────────────────────────────────────────── */

    private static final int NON_EXISTENT_USER_ID = XlsxDataReader.getInt("nonexistent.id");

    @Test(priority = 50, description = "GET /api/admin/users with an X-User-Id of a non-admin (employee) is rejected")
    public void getAllUsers_nonAdminCaller_isForbidden() {
        TestContext.requireEmployee();
        given().spec(spec())
                .header("X-User-Id", TestContext.employeeId)
        .when().get("/api/admin/users")
        .then().statusCode(oneOf(401, 403));
    }

    @Test(priority = 51, description = "PUT /api/admin/users/{userId}/toggle-status on an unknown userId is rejected with 404")
    public void toggleStatus_unknownTarget_returns404() {
        TestContext.requireAdmin();
        given().spec(spec())
                .header("X-User-Id", TestContext.adminId)
        .when().put("/api/admin/users/{userId}/toggle-status", NON_EXISTENT_USER_ID)
        .then().statusCode(oneOf(400, 404));
    }
}
