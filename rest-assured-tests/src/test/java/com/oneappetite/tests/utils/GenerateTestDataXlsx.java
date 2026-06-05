package com.oneappetite.tests.utils;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One-shot utility that (re)creates {@code src/test/resources/testdata.xlsx}.
 * Run with: {@code mvn -q test-compile exec:java -Dexec.mainClass=com.oneappetite.tests.utils.GenerateTestDataXlsx -Dexec.classpathScope=test}
 * Kept in the repo so the spreadsheet can be regenerated deterministically if it
 * is ever lost or corrupted; never invoked by the test suite itself.
 *
 * <p>Data is split across one sheet per module so the workbook is easy to scan
 * in Excel. Keys are globally unique, so the reader simply scans every sheet.
 */
public final class GenerateTestDataXlsx {

    private GenerateTestDataXlsx() {}

    public static void main(String[] args) throws Exception {
        Map<String, Map<String, String>> sheets = new LinkedHashMap<>();

        // ---- Common -------------------------------------------------------
        Map<String, String> common = new LinkedHashMap<>();
        common.put("corporate.domain",     "cognizant.com");
        common.put("password.default",     "Pass@1234");
        common.put("password.new",         "Newpass@1234");
        common.put("nonexistent.id",       "99999999");
        sheets.put("Common", common);

        // ---- Auth / registration ------------------------------------------
        Map<String, String> auth = new LinkedHashMap<>();
        auth.put("employee.name",          "Auto Employee");
        auth.put("employee.role",          "EMPLOYEE");
        auth.put("admin.name",             "Auto Admin");
        auth.put("admin.role",             "ADMIN");
        auth.put("vendor.owner.name",      "Auto Vendor Owner");
        auth.put("vendor.description",     "Automated test stall");
        auth.put("vendor.floor",           "Ground");
        auth.put("vendor.wing",            "A");
        auth.put("vendor.name.prefix",     "Auto Stall");
        auth.put("email.prefix.employee",  "emp");
        auth.put("email.prefix.vendor",    "vendor");
        auth.put("email.prefix.admin",     "admin");
        auth.put("email.prefix.nopwd",     "nopwd");
        auth.put("email.prefix.dup1",      "dup1");
        auth.put("email.prefix.dup2",      "dup2");
        auth.put("email.prefix.dupemail",  "dupemail");
        auth.put("email.prefix.ghost",     "ghost");
        auth.put("email.malformed",        "not-an-email-address");
        auth.put("otp.malformed",          "12");
        auth.put("otp.invalid",            "999999");
        auth.put("password.wrong",         "WrongPass@1");
        auth.put("password.brandnew",      "BrandNew@123");
        sheets.put("Auth", auth);

        // ---- Users --------------------------------------------------------
        Map<String, String> users = new LinkedHashMap<>();
        users.put("user.updated.name",     "Updated Name");
        users.put("password.weak",         "abcdef");
        users.put("password.wrongCurrent", "NotMyPassword@9");
        sheets.put("Users", users);

        // ---- Menu ---------------------------------------------------------
        Map<String, String> menu = new LinkedHashMap<>();
        menu.put("menu.item.name",              "Auto Dosa");
        menu.put("menu.item.name.updated",      "Auto Dosa XL");
        menu.put("menu.item.category",          "Main Course");
        menu.put("menu.item.mealCourse",        "Lunch");
        menu.put("menu.item.dietaryType",       "Veg");
        menu.put("menu.item.quantity",          "25");
        menu.put("menu.item.minPrepTime",       "10");
        menu.put("menu.item.inStock",           "true");
        menu.put("menu.item.price.initial",     "60.0");
        menu.put("menu.item.price.updated",     "75.0");
        menu.put("menu.item.ghost.name",        "Ghost Item");
        menu.put("menu.item.ghost.price",       "50.0");
        menu.put("menu.item.cheap.name",        "Cheap Item");
        menu.put("menu.item.cheap.price",       "-10.0");
        menu.put("menu.item.ghostUpdate.name",  "Ghost Update");
        menu.put("menu.item.ghostUpdate.price", "80.0");
        sheets.put("Menu", menu);

        // ---- Wallet -------------------------------------------------------
        Map<String, String> wallet = new LinkedHashMap<>();
        wallet.put("wallet.topup.amount",           "500.0");
        wallet.put("wallet.topup.upiId",            "test.user@upi");
        wallet.put("wallet.topup.negativeAmount",   "-100.0");
        wallet.put("wallet.topup.unknownAmount",    "100.0");
        wallet.put("wallet.topup.bootstrap.amount", "10.0");
        wallet.put("wallet.topup.bootstrap.upiId",  "bootstrap@upi");
        sheets.put("Wallet", wallet);

        // ---- Orders -------------------------------------------------------
        Map<String, String> orders = new LinkedHashMap<>();
        orders.put("order.status.preparing", "PREPARING");
        orders.put("order.status.ready",     "READY");
        orders.put("order.status.invalid",   "NOT_A_REAL_STATUS");
        sheets.put("Orders", orders);

        Path outDir = Paths.get("src", "test", "resources");
        Files.createDirectories(outDir);
        Path outFile = outDir.resolve("testdata.xlsx");

        int totalRows = 0;
        try (XSSFWorkbook wb = new XSSFWorkbook();
             FileOutputStream out = new FileOutputStream(outFile.toFile())) {

            for (Map.Entry<String, Map<String, String>> e : sheets.entrySet()) {
                Sheet sheet = wb.createSheet(e.getKey());
                Row header = sheet.createRow(0);
                header.createCell(0).setCellValue("key");
                header.createCell(1).setCellValue("value");

                int rowIdx = 1;
                for (Map.Entry<String, String> kv : e.getValue().entrySet()) {
                    Row row = sheet.createRow(rowIdx++);
                    row.createCell(0).setCellValue(kv.getKey());
                    row.createCell(1).setCellValue(kv.getValue());
                    totalRows++;
                }
                sheet.setColumnWidth(0, 9000);
                sheet.setColumnWidth(1, 12000);
            }

            wb.write(out);
        }

        System.out.println("Wrote " + outFile.toAbsolutePath()
                + " — " + sheets.size() + " sheets, " + totalRows + " entries");
    }
}
