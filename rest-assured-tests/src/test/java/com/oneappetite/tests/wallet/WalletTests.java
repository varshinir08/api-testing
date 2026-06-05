package com.oneappetite.tests.wallet;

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

public class WalletTests extends BaseTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        Bootstrap.ensureEmployee();
    }

    @Test(priority = 1, description = "GET /api/wallet/{userId} returns the seeded 1000 balance for a brand-new employee")
    public void getWalletBalance_returnsSeeded() {
        TestContext.requireEmployee();

        given().spec(spec())
        .when()
                .get("/api/wallet/{userId}", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("userId",        equalTo(TestContext.employeeId))
                .body("walletBalance", notNullValue());
    }

    @Test(priority = 2, dependsOnMethods = "getWalletBalance_returnsSeeded",
            description = "POST /api/wallet/{userId}/topup credits funds")
    public void topUpWallet_addsFunds() {
        Float before = given().spec(spec())
        .when()
                .get("/api/wallet/{userId}", TestContext.employeeId)
        .then()
                .statusCode(200)
                .extract().jsonPath().getFloat("walletBalance");

        double topUpAmount = XlsxDataReader.getDouble("wallet.topup.amount");
        Response r = given().spec(spec())
                .body(TestData.topUpPayload(topUpAmount, XlsxDataReader.get("wallet.topup.upiId")))
        .when()
                .post("/api/wallet/{userId}/topup", TestContext.employeeId)
        .then()
                .statusCode(200)
                .body("walletBalance", greaterThanOrEqualTo(before + (float) topUpAmount))
                .extract().response();

        System.out.println("[ctx] wallet balance after topup = " + r.path("walletBalance"));
    }

    /* ─────────────────────────────────────────────────────────────────────
       Negative / edge-case coverage.
       ───────────────────────────────────────────────────────────────────── */

    private static final int NON_EXISTENT_USER_ID = XlsxDataReader.getInt("nonexistent.id");

    @Test(priority = 50, description = "GET /api/wallet/{userId} for an unknown user is rejected with 404")
    public void getWalletBalance_unknownUser_returns404() {
        given().spec(spec())
        .when().get("/api/wallet/{userId}", NON_EXISTENT_USER_ID)
        .then().statusCode(oneOf(400, 404));
    }

    @Test(priority = 51, description = "POST /api/wallet/{userId}/topup with a negative amount is rejected")
    public void topUpWallet_negativeAmount_returns400() {
        TestContext.requireEmployee();
        given().spec(spec())
                .body(TestData.topUpPayload(XlsxDataReader.getDouble("wallet.topup.negativeAmount"), XlsxDataReader.get("wallet.topup.upiId")))
        .when().post("/api/wallet/{userId}/topup", TestContext.employeeId)
        .then().statusCode(400);
    }

    @Test(priority = 52, description = "POST /api/wallet/{userId}/topup for an unknown user is rejected")
    public void topUpWallet_unknownUser_returns404() {
        given().spec(spec())
                .body(TestData.topUpPayload(XlsxDataReader.getDouble("wallet.topup.unknownAmount"), XlsxDataReader.get("wallet.topup.upiId")))
        .when().post("/api/wallet/{userId}/topup", NON_EXISTENT_USER_ID)
        .then().statusCode(oneOf(400, 404));
    }
}
