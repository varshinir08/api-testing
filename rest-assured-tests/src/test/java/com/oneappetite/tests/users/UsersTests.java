package com.oneappetite.tests.users;

import com.oneappetite.tests.base.BaseTest;
import com.oneappetite.tests.utils.Bootstrap;
import com.oneappetite.tests.utils.TestContext;
import com.oneappetite.tests.utils.TestData;
import com.oneappetite.tests.utils.XlsxDataReader;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.oneOf;

public class UsersTests extends BaseTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        Bootstrap.ensureEmployee();
        Bootstrap.ensureVendor();
    }

    @Test(priority = 1, description = "GET /api/users/{userId} returns the freshly-created employee profile")
    public void getProfile_returnsCreatedEmployee() {
        TestContext.requireEmployee();

        given().spec(spec())
        .when()
                .get("/api/users/{userId}", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("userId", equalTo(TestContext.employeeId))
                .body("email",  equalTo(TestContext.employeeEmail))
                .body("role",   equalTo(XlsxDataReader.get("employee.role")));
    }

    @Test(priority = 2, description = "PUT /api/users/{userId} updates name and phone on the cached employee")
    public void updateProfile_updatesFields() {
        TestContext.requireEmployee();

        String newPhone = TestData.randomTenDigitPhone();
        String updatedName = XlsxDataReader.get("user.updated.name");
        Map<String, Object> body = Map.of("name", updatedName, "phone", newPhone);

        given().spec(spec())
                .body(body)
        .when()
                .put("/api/users/{userId}", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("name",  equalTo(updatedName))
                .body("phone", equalTo(newPhone));

        TestContext.employeePhone = newPhone;
    }

    @Test(priority = 3, description = "PUT /api/users/{userId}/password rotates the password and we cache the new one")
    public void changePassword_returnsOk() {
        TestContext.requireEmployee();

        Map<String, Object> body = Map.of(
                "currentPassword", TestContext.employeePassword,
                "newPassword",     TestData.NEW_PASSWORD);

        given().spec(spec())
                .body(body)
        .when()
                .put("/api/users/{userId}/password", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("message", notNullValue());

        TestContext.employeePassword = TestData.NEW_PASSWORD;
    }

    @Test(priority = 4, dependsOnMethods = "changePassword_returnsOk",
            description = "POST /api/auth/login with the new password confirms the rotation")
    public void login_withNewPassword_succeeds() {
        given().spec(spec())
                .body(TestData.loginPayload(TestContext.employeeEmail, TestContext.employeePassword, XlsxDataReader.get("employee.role")))
        .when()
                .post("/api/auth/login")
        .then()
                .statusCode(200)
                .body("userId", equalTo(TestContext.employeeId));
    }

    @Test(priority = 5, description = "PUT /api/users/{userId}/notifications toggles the flag")
    public void toggleNotifications_returnsUpdated() {
        TestContext.requireEmployee();

        given().spec(spec())
                .queryParam("enabled", false)
        .when()
                .put("/api/users/{userId}/notifications", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("notificationsEnabled", equalTo(false));

        given().spec(spec())
                .queryParam("enabled", true)
        .when()
                .put("/api/users/{userId}/notifications", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("notificationsEnabled", equalTo(true));
    }

    @Test(priority = 6, description = "GET /api/users/{vendorId}/locations returns primary plus extras for the cached vendor")
    public void getVendorLocations_returnsList() {
        TestContext.requireVendor();

        given().spec(spec())
        .when()
                .get("/api/users/{vendorId}/locations", TestContext.vendorId)
        .then()
                .statusCode(200)
                .body("vendorId",                  equalTo(TestContext.vendorId))
                .body("primaryBuilding.buildingId", equalTo(TestContext.buildingId))
                .body("additionalBuildings",        notNullValue());
    }

    /* ─────────────────────────────────────────────────────────────────────
       Backend bug: PUT /api/users/{id}/password only enforces @Size(min=6)
       on newPassword — none of the uppercase/digit/special-character rules
       that POST /api/auth/register enforces. So "abcdef" is currently
       accepted as a new password even though registration would reject it.
       This test asserts the *correct* behaviour (HTTP 400) and will stay
       red until ChangePasswordRequest gets the same @Pattern as
       RegisterRequest.password.
       ───────────────────────────────────────────────────────────────────── */
    @Test(priority = 65, dependsOnMethods = "changePassword_returnsOk",
            description = "Change-password should reject a weak 6-char password (no upper/digit/special), matching the register rules")
    public void changePassword_weakPassword_shouldBeRejected() {
        String weakPassword = XlsxDataReader.get("password.weak"); // fails RegisterRequest's @Pattern
        Map<String, Object> body = Map.of(
                "currentPassword", TestContext.employeePassword,
                "newPassword",     weakPassword);

        given().spec(spec())
                .body(body)
        .when()
                .put("/api/users/{userId}/password", TestContext.employeeId)
        .then()
                .statusCode(400);
    }

    /* ─────────────────────────────────────────────────────────────────────
       Negative / edge-case coverage.
       ───────────────────────────────────────────────────────────────────── */

    private static final int NON_EXISTENT_USER_ID = XlsxDataReader.getInt("nonexistent.id");

    @Test(priority = 50, description = "GET /api/users/{userId} returns 404 for a userId that does not exist")
    public void getProfile_nonExistentUser_returns404() {
        given().spec(spec())
        .when().get("/api/users/{userId}", NON_EXISTENT_USER_ID)
        .then().statusCode(oneOf(400, 404));
    }

    @Test(priority = 51, description = "PUT /api/users/{userId}/password with wrong currentPassword is rejected")
    public void changePassword_wrongCurrent_returns4xx() {
        TestContext.requireEmployee();
        Map<String, Object> body = Map.of(
                "currentPassword", XlsxDataReader.get("password.wrongCurrent"),
                "newPassword",     TestData.NEW_PASSWORD);

        given().spec(spec()).body(body)
        .when().put("/api/users/{userId}/password", TestContext.employeeId)
        .then().statusCode(oneOf(400, 401, 403));
    }

    @Test(priority = 52, description = "GET /api/users/{vendorId}/locations returns 404 for an unknown vendor")
    public void getVendorLocations_nonExistent_returns404() {
        given().spec(spec())
        .when().get("/api/users/{vendorId}/locations", NON_EXISTENT_USER_ID)
        .then().statusCode(oneOf(400, 404));
    }

    @Test(priority = 7, description = "PUT /api/users/{vendorId}/locations swaps the extras list")
    public void updateVendorLocations_acceptsList() {
        TestContext.requireVendor();

        // assign the secondary building (or the primary again if there's only one)
        Map<String, Object> body = Map.of("buildingIds", List.of(TestContext.secondaryBuildingId));

        given().spec(spec())
                .body(body)
        .when()
                .put("/api/users/{vendorId}/locations", TestContext.vendorId)
        .then()
                .statusCode(200);

        // clear extras to keep downstream tests deterministic
        given().spec(spec())
                .body(Map.of("buildingIds", List.of()))
        .when()
                .put("/api/users/{vendorId}/locations", TestContext.vendorId)
        .then()
                .statusCode(200);
    }
}
