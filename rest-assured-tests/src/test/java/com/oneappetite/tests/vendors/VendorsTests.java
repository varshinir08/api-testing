package com.oneappetite.tests.vendors;

import com.oneappetite.tests.base.BaseTest;
import com.oneappetite.tests.utils.Bootstrap;
import com.oneappetite.tests.utils.TestContext;
import com.oneappetite.tests.utils.XlsxDataReader;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.restassured.response.Response;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.equalToIgnoringCase;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;

public class VendorsTests extends BaseTest {

    @BeforeClass(alwaysRun = true)
    public void seed() {
        Bootstrap.ensureVendor();
    }

    @Test(priority = 1, description = "GET /vendors/building/{buildingId} lists vendors and includes the one we just created")
    public void getVendorsByBuilding_includesCreatedVendor() {
        TestContext.requireBuilding();
        TestContext.requireVendor();

        given().spec(spec())
        .when()
                .get("/vendors/building/{buildingId}", TestContext.buildingId)
        .then()
                .statusCode(200)
                .body("size()",   greaterThanOrEqualTo(1))
                .body("userId",   hasItem(TestContext.vendorId));
    }

    @Test(priority = 2, description = "GET /vendors/veg/{buildingId} returns only Veg vendors")
    public void getVegVendors_filtersByType() {
        TestContext.requireBuilding();

        given().spec(spec())
        .when()
                .get("/vendors/veg/{buildingId}", TestContext.buildingId)
        .then()
                .statusCode(200)
                .body("vendorType", everyItem(equalToIgnoringCase("Veg")));
    }

    @Test(priority = 3, description = "GET /vendors/nonveg/{buildingId} returns only NonVeg vendors")
    public void getNonVegVendors_filtersByType() {
        TestContext.requireBuilding();

        given().spec(spec())
        .when()
                .get("/vendors/nonveg/{buildingId}", TestContext.buildingId)
        .then()
                .statusCode(200)
                .body("vendorType", everyItem(equalToIgnoringCase("NonVeg")));
    }

    /* ─────────────────────────────────────────────────────────────────────
       Negative / edge-case coverage.
       ───────────────────────────────────────────────────────────────────── */

    private static final int NON_EXISTENT_BUILDING_ID = XlsxDataReader.getInt("nonexistent.id");

    @Test(priority = 50, description = "GET /vendors/building/{buildingId} for unknown building is 404 or 200 with empty list")
    public void getVendorsByBuilding_unknown_returnsNotFoundOrEmpty() {
        Response r = given().spec(spec())
                .when().get("/vendors/building/{buildingId}", NON_EXISTENT_BUILDING_ID);

        int code = r.statusCode();
        if (code == 200) {
            r.then().body("size()", equalTo(0));
        } else {
            org.testng.Assert.assertTrue(code == 404 || code == 400,
                    "Expected 200(empty)/400/404 but got " + code);
        }
    }
}
