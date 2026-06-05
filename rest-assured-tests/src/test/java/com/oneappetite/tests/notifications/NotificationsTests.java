package com.oneappetite.tests.notifications;

import com.oneappetite.tests.base.BaseTest;
import com.oneappetite.tests.utils.Bootstrap;
import com.oneappetite.tests.utils.TestContext;
import com.oneappetite.tests.utils.XlsxDataReader;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.notNullValue;

public class NotificationsTests extends BaseTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        Bootstrap.ensureNotification();
    }

    @Test(priority = 1, description = "GET /api/notifications/{userId} returns up to 20 latest entries; top-up and order updates should have produced at least one")
    public void getNotifications_returnsRecent() {
        TestContext.requireEmployee();

        given().spec(spec())
        .when()
                .get("/api/notifications/{userId}", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(1))
                .body("size()", lessThanOrEqualTo(20));
    }

    @Test(priority = 2, dependsOnMethods = "getNotifications_returnsRecent",
            description = "PUT /api/notifications/{userId}/mark-all-read returns the bulk-update result")
    public void markAllRead_returnsOk() {
        given().spec(spec())
        .when()
                .put("/api/notifications/{userId}/mark-all-read", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("$", notNullValue());
    }

    /* ─────────────────────────────────────────────────────────────────────
       Backend bug: GET /api/notifications/{userId} for a userId that does
       NOT exist currently returns HTTP 200 with an empty list. The correct
       behaviour is HTTP 404 — NotificationService should look the user up
       first and throw ResourceNotFoundException. This test stays red until
       that's fixed.
       ───────────────────────────────────────────────────────────────────── */
    @Test(priority = 3, description = "Notifications endpoint should return 404 for a non-existent userId, not 200 with []")
    public void getNotifications_nonExistentUser_shouldReturn404() {
        int impossibleId = XlsxDataReader.getInt("nonexistent.id");

        given().spec(spec())
        .when()
                .get("/api/notifications/{userId}", impossibleId)
        .then()
                .statusCode(404);
    }

    /* ─────────────────────────────────────────────────────────────────────
       Additional negative / edge-case coverage.
       ───────────────────────────────────────────────────────────────────── */

    private static final int NON_EXISTENT_USER_ID = XlsxDataReader.getInt("nonexistent.id");

    @Test(priority = 50, description = "PUT /api/notifications/{userId}/mark-all-read for an unknown user is rejected or no-op")
    public void markAllRead_unknownUser_returnsNotFoundOrOk() {
        io.restassured.response.Response r = given().spec(spec())
                .when().put("/api/notifications/{userId}/mark-all-read", NON_EXISTENT_USER_ID);

        org.testng.Assert.assertTrue(r.statusCode() == 200 || r.statusCode() == 404 || r.statusCode() == 400,
                "Expected 200/400/404 but got " + r.statusCode());
    }
}
