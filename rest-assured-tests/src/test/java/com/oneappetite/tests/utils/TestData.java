package com.oneappetite.tests.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TestData {

    public static final String CORPORATE_DOMAIN = XlsxDataReader.get("corporate.domain");
    public static final String DEFAULT_PASSWORD = XlsxDataReader.get("password.default");
    public static final String NEW_PASSWORD     = XlsxDataReader.get("password.new");

    private TestData() {}

    public static String uniqueEmail(String prefix) {
        return prefix + "+" + UUID.randomUUID().toString().substring(0, 8) + "@" + CORPORATE_DOMAIN;
    }

    public static String randomTenDigitPhone() {
        long n = (long) (Math.random() * 9_000_000_000L) + 1_000_000_000L;
        return Long.toString(n);
    }

    public static Map<String, Object> registerEmployeePayload(String email, String phone) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", XlsxDataReader.get("employee.name"));
        body.put("email", email);
        body.put("phone", phone);
        body.put("password", DEFAULT_PASSWORD);
        body.put("role", XlsxDataReader.get("employee.role"));
        return body;
    }

    public static Map<String, Object> registerAdminPayload(String email, String phone) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", XlsxDataReader.get("admin.name"));
        body.put("email", email);
        body.put("phone", phone);
        body.put("password", DEFAULT_PASSWORD);
        body.put("role", XlsxDataReader.get("admin.role"));
        return body;
    }

    public static Map<String, Object> registerVendorPayload(String email, String phone, int buildingId, String vendorName) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", XlsxDataReader.get("vendor.owner.name"));
        body.put("email", email);
        body.put("phone", phone);
        body.put("password", DEFAULT_PASSWORD);
        body.put("vendorName", vendorName);
        body.put("vendorDescription", XlsxDataReader.get("vendor.description"));
        body.put("buildingId", buildingId);
        body.put("floor", XlsxDataReader.get("vendor.floor"));
        body.put("wing", XlsxDataReader.get("vendor.wing"));
        return body;
    }

    public static Map<String, Object> loginPayload(String email, String password, String role) {
        Map<String, Object> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);
        body.put("role", role);
        return body;
    }

    public static Map<String, Object> menuItemPayload(String itemName, double price) {
        Map<String, Object> body = new HashMap<>();
        body.put("itemName", itemName);
        body.put("category", XlsxDataReader.get("menu.item.category"));
        body.put("mealCourse", XlsxDataReader.get("menu.item.mealCourse"));
        body.put("dietaryType", XlsxDataReader.get("menu.item.dietaryType"));
        body.put("price", price);
        body.put("quantityAvailable", XlsxDataReader.getInt("menu.item.quantity"));
        body.put("isInStock", XlsxDataReader.getBoolean("menu.item.inStock"));
        body.put("minPrepTime", XlsxDataReader.getInt("menu.item.minPrepTime"));
        return body;
    }

    public static Map<String, Object> cartAddPayload(int userId, int menuItemId, int quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("userId", userId);
        body.put("menuItemId", menuItemId);
        body.put("quantity", quantity);
        return body;
    }

    public static Map<String, Object> topUpPayload(double amount, String upiId) {
        Map<String, Object> body = new HashMap<>();
        body.put("amount", amount);
        body.put("upiId", upiId);
        return body;
    }
}
