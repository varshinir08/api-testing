package com.oneappetite.tests.utils;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Generates an ExtentReports Spark HTML report at
 * target/extent-reports/Spark-{timestamp}.html for every TestNG run.
 *
 * Registered in testng.xml via <listeners>.
 */
public class ExtentTestListener implements ISuiteListener, ITestListener {

    private static ExtentReports extent;
    private static final ThreadLocal<ExtentTest> CURRENT = new ThreadLocal<>();

    @Override
    public void onStart(ISuite suite) {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        File outDir = new File("target/extent-reports");
        //noinspection ResultOfMethodCallIgnored
        outDir.mkdirs();

        ExtentSparkReporter spark = new ExtentSparkReporter(
                outDir.getPath() + "/Spark-" + stamp + ".html");
        spark.config().setTheme(Theme.DARK);
        spark.config().setDocumentTitle("OneAppetite API Suite");
        spark.config().setReportName("REST Assured — positive + negative coverage");

        extent = new ExtentReports();
        extent.attachReporter(spark);
        extent.setSystemInfo("Base URI",
                ConfigManager.get("baseUri", "https://oneappetite.onrender.com"));
        extent.setSystemInfo("Suite", suite.getName());
        extent.setSystemInfo("Started", stamp);
        extent.setSystemInfo("Java", System.getProperty("java.version"));
        extent.setSystemInfo("OS", System.getProperty("os.name"));
    }

    @Override
    public void onFinish(ISuite suite) {
        if (extent != null) extent.flush();
    }

    @Override
    public void onTestStart(ITestResult result) {
        String name = result.getMethod().getMethodName();
        String desc = result.getMethod().getDescription();

        ExtentTest t = extent.createTest(name, desc != null ? desc : "");
        // Tag by simple class name so the report groups by module (Auth, Cart, ...).
        String simpleClass = result.getTestClass().getRealClass().getSimpleName();
        t.assignCategory(simpleClass);
        CURRENT.set(t);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ExtentTest t = CURRENT.get();
        if (t != null) t.log(Status.PASS, "Passed");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ExtentTest t = CURRENT.get();
        if (t == null) return;
        Throwable err = result.getThrowable();
        if (err != null) t.fail(err);
        else t.log(Status.FAIL, "Failed");
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        ExtentTest t = CURRENT.get();
        if (t == null) return;
        Throwable err = result.getThrowable();
        if (err != null) t.skip(err);
        else t.log(Status.SKIP, "Skipped");
    }

    @Override
    public void onTestFailedButWithinSuccessPercentage(ITestResult result) {
        // not used
    }

    @Override
    public void onStart(ITestContext context) {
        // per-<test> block start — no-op (we initialize once at suite level)
    }

    @Override
    public void onFinish(ITestContext context) {
        // per-<test> block end — no-op
    }
}
