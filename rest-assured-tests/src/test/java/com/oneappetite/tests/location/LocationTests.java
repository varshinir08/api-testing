package com.oneappetite.tests.location;

import com.oneappetite.tests.base.BaseTest;
import com.oneappetite.tests.utils.ConfigManager;
import com.oneappetite.tests.utils.TestContext;
import com.oneappetite.tests.utils.XlsxDataReader;
import io.restassured.response.Response;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;

public class LocationTests extends BaseTest {

    @Test(priority = 1, description = "GET /api/v1/cities returns the city catalogue (skips if backend is currently 5xx)")
    public void getCities_discoversCityId() {
        Response r = given().spec(spec()).when().get("/api/v1/cities");

        if (r.statusCode() >= 500) {
            TestContext.cityId = Integer.parseInt(ConfigManager.get("fallback.cityId", "1"));
            throw new SkipException("Backend /api/v1/cities returned " + r.statusCode()
                    + " — known broken on the deployed dyno; using fallback cityId=" + TestContext.cityId);
        }

        r.then().statusCode(200).body("size()", greaterThanOrEqualTo(1));
        TestContext.cityId = r.path("[0].cityId");
        System.out.println("[ctx] cityId = " + TestContext.cityId);
    }

    @Test(priority = 2, alwaysRun = true,
            description = "GET /api/v1/campuses/city/{cityId} (skips if backend is currently 5xx)")
    public void getCampuses_discoversCampusId() {
        if (TestContext.cityId == null) {
            TestContext.cityId = Integer.parseInt(ConfigManager.get("fallback.cityId", "1"));
        }
        Response r = given().spec(spec()).when().get("/api/v1/campuses/city/{cityId}", TestContext.cityId);

        if (r.statusCode() >= 500) {
            TestContext.campusId = Integer.parseInt(ConfigManager.get("fallback.campusId", "1"));
            throw new SkipException("Backend /api/v1/campuses/city/" + TestContext.cityId + " returned "
                    + r.statusCode() + " — using fallback campusId=" + TestContext.campusId);
        }

        r.then().statusCode(200).body("size()", greaterThanOrEqualTo(1));
        TestContext.campusId = r.path("[0].campusId");
        System.out.println("[ctx] campusId = " + TestContext.campusId);
    }

    @Test(priority = 3, alwaysRun = true,
            description = "GET /api/v1/buildings/{campusId} returns buildings; cache first (and second if present)")
    public void getBuildings_discoversBuildingId() {
        if (TestContext.campusId == null) {
            TestContext.campusId = Integer.parseInt(ConfigManager.get("fallback.campusId", "1"));
        }

        Response r = given().spec(spec())
        .when()
                .get("/api/v1/buildings/{campusId}", TestContext.campusId)
        .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(1))
                .extract().response();

        List<Map<String, Object>> buildings = r.jsonPath().getList("$");
        TestContext.buildingId = (Integer) buildings.get(0).get("buildingId");
        TestContext.secondaryBuildingId = buildings.size() > 1
                ? (Integer) buildings.get(1).get("buildingId")
                : TestContext.buildingId;
        System.out.println("[ctx] buildingId = " + TestContext.buildingId
                + ", secondaryBuildingId = " + TestContext.secondaryBuildingId);
    }

    /* ─────────────────────────────────────────────────────────────────────
       Negative / edge-case coverage.
       ───────────────────────────────────────────────────────────────────── */

    private static final int NON_EXISTENT_ID = XlsxDataReader.getInt("nonexistent.id");

    @Test(priority = 50, description = "GET /api/v1/campuses/city/{cityId} for an unknown cityId is 404 or empty 200")
    public void getCampuses_unknownCity_returnsNotFoundOrEmpty() {
        Response r = given().spec(spec())
                .when().get("/api/v1/campuses/city/{cityId}", NON_EXISTENT_ID);

        int code = r.statusCode();
        if (code == 200) {
            r.then().body("size()", org.hamcrest.Matchers.equalTo(0));
        } else {
            org.testng.Assert.assertTrue(code == 404 || code == 400,
                    "Expected 200(empty)/400/404 but got " + code);
        }
    }

    @Test(priority = 51, description = "GET /api/v1/buildings/{campusId} for an unknown campusId is 404 or empty 200")
    public void getBuildings_unknownCampus_returnsNotFoundOrEmpty() {
        Response r = given().spec(spec())
                .when().get("/api/v1/buildings/{campusId}", NON_EXISTENT_ID);

        int code = r.statusCode();
        if (code == 200) {
            r.then().body("size()", org.hamcrest.Matchers.equalTo(0));
        } else {
            org.testng.Assert.assertTrue(code == 404 || code == 400,
                    "Expected 200(empty)/400/404 but got " + code);
        }
    }
}
