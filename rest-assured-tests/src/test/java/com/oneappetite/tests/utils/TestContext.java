package com.oneappetite.tests.utils;

/**
 * Shared mutable state across the suite. Earlier test classes write to it,
 * later ones read from it. TestNG runs the suite serially (parallel=false),
 * so plain statics are fine.
 */
public final class TestContext {

    // Location seed
    public static Integer cityId;
    public static Integer campusId;
    public static Integer buildingId;
    public static Integer secondaryBuildingId;

    // Employee (created by AuthTests)
    public static Integer employeeId;
    public static String  employeeEmail;
    public static String  employeePhone;
    public static String  employeePassword;

    // Vendor (created by AuthTests)
    public static Integer vendorId;
    public static String  vendorEmail;
    public static String  vendorPhone;
    public static String  vendorPassword;
    public static String  vendorName;

    // Admin (created by AuthTests)
    public static Integer adminId;
    public static String  adminEmail;
    public static String  adminPassword;

    // Menu (created by MenuTests)
    public static Integer menuItemId;
    public static Double  menuItemPrice;

    // Cart / Order (created by CartTests + OrdersTests)
    public static Integer orderItemId;
    public static Integer orderId;

    private TestContext() {}

    public static void requireEmployee() {
        if (employeeId == null) {
            throw new IllegalStateException(
                    "TestContext.employeeId is null — AuthTests.registerEmployee must run first");
        }
    }

    public static void requireVendor() {
        if (vendorId == null) {
            throw new IllegalStateException(
                    "TestContext.vendorId is null — AuthTests.registerVendor must run first");
        }
    }

    public static void requireAdmin() {
        if (adminId == null) {
            throw new IllegalStateException(
                    "TestContext.adminId is null — AuthTests.registerAdmin must run first");
        }
    }

    public static void requireBuilding() {
        if (buildingId == null) {
            throw new IllegalStateException(
                    "TestContext.buildingId is null — LocationTests must run first");
        }
    }

    public static void requireMenuItem() {
        if (menuItemId == null) {
            throw new IllegalStateException(
                    "TestContext.menuItemId is null — MenuTests.createMenuItem must run first");
        }
    }
}
