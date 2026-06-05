package com.oneappetite.tests.utils;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads test data from /testdata.xlsx on the test classpath.
 *
 * <p>The workbook has one sheet per module (Common, Auth, Users, Menu, Wallet,
 * Orders). Every sheet has two columns: {@code key} and {@code value}, with the
 * first row as the header. Keys are globally unique across sheets; the reader
 * scans every sheet and exposes a single flat lookup.
 */
public final class XlsxDataReader {

    private static final String RESOURCE = "/testdata.xlsx";
    private static final Map<String, String> DATA = new HashMap<>();

    static {
        try (InputStream in = XlsxDataReader.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("testdata.xlsx not found on classpath at " + RESOURCE);
            }
            try (Workbook wb = WorkbookFactory.create(in)) {
                for (int s = 0; s < wb.getNumberOfSheets(); s++) {
                    Sheet sheet = wb.getSheetAt(s);
                    boolean headerSkipped = false;
                    for (Row row : sheet) {
                        if (!headerSkipped) {
                            headerSkipped = true;
                            continue;
                        }
                        Cell keyCell = row.getCell(0);
                        Cell valueCell = row.getCell(1);
                        if (keyCell == null) continue;
                        String key = cellToString(keyCell).trim();
                        if (key.isEmpty()) continue;
                        String value = valueCell == null ? "" : cellToString(valueCell);
                        String prior = DATA.put(key, value);
                        if (prior != null && !prior.equals(value)) {
                            throw new IllegalStateException("Duplicate key '" + key
                                    + "' across sheets in " + RESOURCE
                                    + " with different values: '" + prior + "' vs '" + value + "'");
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load " + RESOURCE, e);
        }
    }

    private XlsxDataReader() {}

    public static String get(String key) {
        String v = DATA.get(key);
        if (v == null) {
            throw new IllegalStateException("No value for key '" + key + "' in " + RESOURCE);
        }
        return v;
    }

    public static int getInt(String key) {
        return (int) Double.parseDouble(get(key));
    }

    public static double getDouble(String key) {
        return Double.parseDouble(get(key));
    }

    public static boolean getBoolean(String key) {
        return Boolean.parseBoolean(get(key));
    }

    private static String cellToString(Cell cell) {
        switch (cell.getCellType()) {
            case STRING:  return cell.getStringCellValue();
            case BOOLEAN: return Boolean.toString(cell.getBooleanCellValue());
            case NUMERIC:
                double d = cell.getNumericCellValue();
                if (d == Math.floor(d) && !Double.isInfinite(d)) {
                    return Long.toString((long) d);
                }
                return Double.toString(d);
            case FORMULA: return cell.getCellFormula();
            default:      return "";
        }
    }
}
