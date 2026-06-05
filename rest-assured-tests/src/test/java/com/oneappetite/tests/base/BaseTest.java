package com.oneappetite.tests.base;

import com.oneappetite.tests.utils.ConfigManager;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.testng.annotations.BeforeSuite;

public abstract class BaseTest {

    protected static RequestSpecification jsonSpec;
    private static volatile boolean warmedUp = false;
    private static volatile boolean configured = false;

    /** Static accessor so Bootstrap (which runs in @BeforeClass) can reuse the configured spec. */
    public static RequestSpecification jsonSpec() {
        if (jsonSpec == null) {
            new BaseTest() {}.configureRestAssured();
        }
        return jsonSpec;
    }

    @BeforeSuite(alwaysRun = true)
    public void configureRestAssured() {
        if (configured) return;
        configured = true;

        RestAssured.baseURI = ConfigManager.get("baseUri", "https://oneappetite.onrender.com");

        // Render uses a real cert chain, but corporate JDKs / Zscaler proxies often
        // strip and re-sign it, breaking PKIX validation. Skip cert verification
        // — this is automation against a public dev environment, not production.
        RestAssured.useRelaxedHTTPSValidation();

        int connectTimeout = Integer.parseInt(ConfigManager.get("http.connectTimeoutMs", "60000"));
        int socketTimeout  = Integer.parseInt(ConfigManager.get("http.socketTimeoutMs", "120000"));

        // Use the legacy Apache HttpClient param keys as plain strings so we don't
        // depend on org.apache.http.params (HttpClient 4) — rest-assured 5.5+ ships
        // HttpClient 5 and the old constants are no longer on the classpath.
        RestAssuredConfig config = RestAssured.config().httpClient(
                HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", connectTimeout)
                        .setParam("http.socket.timeout",     socketTimeout));

        RestAssured.config = config;

        jsonSpec = new RequestSpecBuilder()
                .setBaseUri(RestAssured.baseURI)
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .setConfig(config)
                .setRelaxedHTTPSValidation()
                .addFilter(new RequestLoggingFilter())
                .addFilter(new ResponseLoggingFilter())
                .build();

        waitForRenderColdStart();
    }

    /**
     * Render's free dyno sleeps after ~15 min of inactivity. The first request
     * after a sleep may take 30-60s, or briefly return 502/503 while the
     * service is booting. We probe before any real assertion runs.
     */
    private void waitForRenderColdStart() {
        if (warmedUp) return;

        int maxAttempts = Integer.parseInt(ConfigManager.get("warmup.maxAttempts", "12"));
        long delayMs    = Long.parseLong(ConfigManager.get("warmup.delayMs", "5000"));

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                Response r = io.restassured.RestAssured.given()
                        .config(RestAssured.config)
                        .relaxedHTTPSValidation()
                        .when()
                        .get("/actuator/health");

                int code = r.statusCode();
                // Any HTTP response means the dyno is awake and routing —
                // we don't care whether the probe endpoint itself is healthy.
                if (code > 0) {
                    System.out.println("[warmup] backend reachable after " + attempt + " attempt(s), HTTP " + code);
                    warmedUp = true;
                    return;
                }
            } catch (Exception e) {
                System.out.println("[warmup] attempt " + attempt + "/" + maxAttempts + " failed (likely cold start): " + e.getMessage());
            }
            try { Thread.sleep(delayMs); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
        }
        System.out.println("[warmup] giving up after " + maxAttempts + " attempts — tests will continue and report real failures");
        warmedUp = true;
    }

    protected RequestSpecification spec() {
        return jsonSpec;
    }
}
