package com.oneappetite.tests.auth;

import com.oneappetite.tests.base.BaseTest;
import com.oneappetite.tests.utils.Bootstrap;
import com.oneappetite.tests.utils.TestContext;
import com.oneappetite.tests.utils.TestData;
import com.oneappetite.tests.utils.XlsxDataReader;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.oneOf;

public class AuthTests extends BaseTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        // AuthTests needs a building id to register a vendor. If LocationTests
        // didn't run earlier in the suite, fetch one ourselves.
        Bootstrap.ensureLocation();
    }

    @Test(priority = 1, description = "POST /api/auth/register creates a fresh employee and we cache its id + credentials")
    public void registerEmployee_returnsCreated() {
        String email = TestData.uniqueEmail(XlsxDataReader.get("email.prefix.employee"));
        String phone = TestData.randomTenDigitPhone();
        Map<String, Object> body = TestData.registerEmployeePayload(email, phone);

        Response r = given().spec(spec())
                .body(body)
        .when()
                .post("/api/auth/register")
        .then()
                .statusCode(201)
                .body("email", equalTo(email))
                .body("role", equalTo(XlsxDataReader.get("employee.role")))
                .body("userId", notNullValue())
                .extract().response();

        TestContext.employeeId       = r.path("userId");
        TestContext.employeeEmail    = email;
        TestContext.employeePhone    = phone;
        TestContext.employeePassword = TestData.DEFAULT_PASSWORD;
        System.out.println("[ctx] employeeId = " + TestContext.employeeId + ", email = " + email);
    }

    @Test(priority = 2, description = "POST /api/auth/register/vendor binds a fresh vendor to the discovered building")
    public void registerVendor_returnsCreated() {
        TestContext.requireBuilding();

        String email      = TestData.uniqueEmail(XlsxDataReader.get("email.prefix.vendor"));
        String phone      = TestData.randomTenDigitPhone();
        String vendorName = XlsxDataReader.get("vendor.name.prefix") + " " + UUID.randomUUID().toString().substring(0, 5);
        Map<String, Object> body = TestData.registerVendorPayload(email, phone, TestContext.buildingId, vendorName);

        Response r = given().spec(spec())
                .body(body)
        .when()
                .post("/api/auth/register/vendor")
        .then()
                .statusCode(201)
                .body("email", equalTo(email))
                .body("vendorName", equalTo(vendorName))
                .body("userId", notNullValue())
                .extract().response();

        TestContext.vendorId       = r.path("userId");
        TestContext.vendorEmail    = email;
        TestContext.vendorPhone    = phone;
        TestContext.vendorPassword = TestData.DEFAULT_PASSWORD;
        TestContext.vendorName     = vendorName;
        System.out.println("[ctx] vendorId = " + TestContext.vendorId + ", email = " + email);
    }

    @Test(priority = 3, description = "POST /api/auth/register with role=ADMIN creates a fresh admin")
    public void registerAdmin_returnsCreated() {
        String email = TestData.uniqueEmail(XlsxDataReader.get("email.prefix.admin"));
        String phone = TestData.randomTenDigitPhone();
        Map<String, Object> body = TestData.registerAdminPayload(email, phone);

        Response r = given().spec(spec())
                .body(body)
        .when()
                .post("/api/auth/register")
        .then()
                .statusCode(201)
                .body("role", equalTo(XlsxDataReader.get("admin.role")))
                .body("userId", notNullValue())
                .extract().response();

        TestContext.adminId       = r.path("userId");
        TestContext.adminEmail    = email;
        TestContext.adminPassword = TestData.DEFAULT_PASSWORD;
        System.out.println("[ctx] adminId = " + TestContext.adminId + ", email = " + email);
    }

    @Test(priority = 4, description = "POST /api/auth/login returns the cached employee's session payload")
    public void login_employee_returnsSession() {
        TestContext.requireEmployee();

        given().spec(spec())
                .body(TestData.loginPayload(TestContext.employeeEmail, TestContext.employeePassword, XlsxDataReader.get("employee.role")))
        .when()
                .post("/api/auth/login")
        .then()
                .statusCode(200)
                .body("userId", equalTo(TestContext.employeeId))
                .body("email", equalTo(TestContext.employeeEmail))
                .body("role", equalTo(XlsxDataReader.get("employee.role")));
    }

    @Test(priority = 5, description = "POST /api/auth/login with bad password is rejected")
    public void login_invalidPassword_returns4xx() {
        TestContext.requireEmployee();

        given().spec(spec())
                .body(TestData.loginPayload(TestContext.employeeEmail, XlsxDataReader.get("password.wrong"), XlsxDataReader.get("employee.role")))
        .when()
                .post("/api/auth/login")
        .then()
                .statusCode(oneOf(400, 401, 403));
    }

    @Test(priority = 6, description = "POST /api/auth/forgot-password issues an OTP for the registered phone")
    public void forgotPassword_returnsOk() {
        TestContext.requireEmployee();

        given().spec(spec())
                .body(Map.of("phone", TestContext.employeePhone))
        .when()
                .post("/api/auth/forgot-password")
        .then()
                .statusCode(200);
    }

    @Test(priority = 7, description = "POST /api/auth/verify-otp rejects a malformed OTP with 400")
    public void verifyOtp_malformed_returns400() {
        TestContext.requireEmployee();

        given().spec(spec())
                .body(Map.of("phone", TestContext.employeePhone, "otp", XlsxDataReader.get("otp.malformed")))
        .when()
                .post("/api/auth/verify-otp")
        .then()
                .statusCode(400);
    }

    @Test(priority = 8, description = "POST /api/auth/reset-password rejects an obviously wrong OTP")
    public void resetPassword_invalidOtp_returns4xx() {
        TestContext.requireEmployee();

        given().spec(spec())
                .body(Map.of(
                        "phone", TestContext.employeePhone,
                        "otp", XlsxDataReader.get("otp.invalid"),
                        "newPassword", XlsxDataReader.get("password.brandnew")))
        .when()
                .post("/api/auth/reset-password")
        .then()
                .statusCode(oneOf(400, 401, 404));
    }

    /* ─────────────────────────────────────────────────────────────────────
       Backend bugs — these tests assert what the API SHOULD do.
       They will stay red until the backend is fixed.
         · Registration must reject a phone that already exists (409 Conflict
           or 400 Bad Request). Today it allows duplicates, so this test
           fails with "expected 4xx but got 201".
         · Forgot-password must never 500. The lookup should either return a
           user (200) or report "not found" (404). The NonUniqueResultException
           from duplicate phones is a server fault, not a valid response.
       ───────────────────────────────────────────────────────────────────── */

    @Test(priority = 9, description = "Registration should reject a duplicate phone number")
    public void register_duplicatePhone_shouldBeRejected() {
        String phone = TestData.randomTenDigitPhone();

        Map<String, Object> first  = TestData.registerEmployeePayload(TestData.uniqueEmail(XlsxDataReader.get("email.prefix.dup1")), phone);
        Map<String, Object> second = TestData.registerEmployeePayload(TestData.uniqueEmail(XlsxDataReader.get("email.prefix.dup2")), phone);

        // The first registration must succeed (clean phone).
        Response r1 = given().spec(spec()).body(first)
                .when().post("/api/auth/register")
                .then().statusCode(201).extract().response();
        sharedPhone   = phone;
        sharedUserId1 = r1.path("userId");

        // The second one with the same phone must be rejected.
        // Today the backend returns 201 — this assertion fails until that's fixed.
        given().spec(spec()).body(second)
                .when().post("/api/auth/register")
                .then().statusCode(oneOf(400, 409));
    }

    @Test(priority = 10, dependsOnMethods = "register_duplicatePhone_shouldBeRejected",
            description = "Forgot-password must never return HTTP 500 — even when the phone is ambiguous in the DB")
    public void forgotPassword_duplicatePhone_shouldNotReturn500() {
        // If the previous test failed to reject the duplicate, the DB now has
        // two users sharing this phone. The endpoint should still respond
        // with a defined status (200 success or 4xx not-found), never 500.
        given().spec(spec())
                .body(Map.of("phone", sharedPhone))
        .when()
                .post("/api/auth/forgot-password")
        .then()
                .statusCode(oneOf(200, 400, 404));
    }

    // Class-level state used only by the two backend-bug tests above.
    private static String  sharedPhone;
    private static Integer sharedUserId1;

    /* ─────────────────────────────────────────────────────────────────────
       Negative / edge-case coverage. Runs after the positive flow.
       ───────────────────────────────────────────────────────────────────── */

    @Test(priority = 50, description = "POST /api/auth/register without a password returns 400")
    public void register_missingPassword_returns400() {
        Map<String, Object> body = new java.util.HashMap<>(
                TestData.registerEmployeePayload(TestData.uniqueEmail(XlsxDataReader.get("email.prefix.nopwd")), TestData.randomTenDigitPhone()));
        body.remove("password");

        given().spec(spec()).body(body)
        .when().post("/api/auth/register")
        .then().statusCode(400);
    }

    @Test(priority = 51, description = "POST /api/auth/register with malformed email is rejected")
    public void register_malformedEmail_returns400() {
        Map<String, Object> body = TestData.registerEmployeePayload(
                XlsxDataReader.get("email.malformed"), TestData.randomTenDigitPhone());

        given().spec(spec()).body(body)
        .when().post("/api/auth/register")
        .then().statusCode(400);
    }

    @Test(priority = 52, description = "POST /api/auth/register with the same email twice is rejected the second time")
    public void register_duplicateEmail_returns4xx() {
        String email = TestData.uniqueEmail(XlsxDataReader.get("email.prefix.dupemail"));
        Map<String, Object> first  = TestData.registerEmployeePayload(email, TestData.randomTenDigitPhone());
        Map<String, Object> second = TestData.registerEmployeePayload(email, TestData.randomTenDigitPhone());

        given().spec(spec()).body(first)
                .when().post("/api/auth/register")
                .then().statusCode(201);

        given().spec(spec()).body(second)
                .when().post("/api/auth/register")
                .then().statusCode(oneOf(400, 409));
    }

    @Test(priority = 53, description = "POST /api/auth/login for an email that was never registered is rejected")
    public void login_unknownEmail_returns4xx() {
        given().spec(spec())
                .body(TestData.loginPayload(
                        XlsxDataReader.get("email.prefix.ghost") + "+" + UUID.randomUUID().toString().substring(0, 6) + "@" + TestData.CORPORATE_DOMAIN,
                        TestData.DEFAULT_PASSWORD,
                        XlsxDataReader.get("employee.role")))
        .when().post("/api/auth/login")
        .then().statusCode(oneOf(400, 401, 403, 404));
    }
}
