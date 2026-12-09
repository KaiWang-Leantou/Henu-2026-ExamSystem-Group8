package com.henu.exam.excel;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.henu.exam.exam.CsvStudentParser;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

/**
 * xlsx / xls 考生名单解析。
 *
 * 容错策略：
 *  - 只读第一个工作表；
 *  - 第一行如果像表头（含"学号""姓名"等），按列名映射；否则按 A=学号 B=姓名 C=班级 D=座位号；
 *  - 学号是数字时用 DataFormatter 转成文本，避免 2023001 变成 2023001.0。
 */
public final class XlsxStudentParser {

    private XlsxStudentParser() {
    }

    public static List<CsvStudentParser.Row> parse(InputStream in) {
        List<CsvStudentParser.Row> rows = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(in)) {
            if (workbook.getNumberOfSheets() == 0) {
                return rows;
            }
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            int snoIdx = 0;
            int nameIdx = 1;
            int classIdx = 2;
            int seatIdx = 3;
            int startRow = 0;

            Row first = sheet.getRow(sheet.getFirstRowNum());
            if (first != null && looksLikeHeader(first, formatter)) {
                Map<String, Integer> map = new HashMap<>();
                for (Cell cell : first) {
                    String key = formatter.formatCellValue(cell).trim().toLowerCase();
                    if (!key.isEmpty()) {
                        map.put(key, cell.getColumnIndex());
                    }
                }
                snoIdx = pick(map, "学号", "sno", "studentno", "no");
                nameIdx = pick(map, "姓名", "sname", "name");
                classIdx = pick(map, "班级", "sclass", "class");
                seatIdx = pick(map, "座位号", "座位", "seatno", "seat");
                startRow = first.getRowNum() + 1;
            }

            for (int i = startRow; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                String sno = cell(row, snoIdx, formatter);
                String sname = cell(row, nameIdx, formatter);
                if (sno.isEmpty() && sname.isEmpty()) {
                    continue;
                }
                rows.add(new CsvStudentParser.Row(sno, sname,
                        cell(row, classIdx, formatter), cell(row, seatIdx, formatter)));
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Excel 解析失败: " + e.getMessage(), e);
        }
        return rows;
    }

    private static boolean looksLikeHeader(Row row, DataFormatter formatter) {
        StringBuilder sb = new StringBuilder();
        for (Cell cell : row) {
            sb.append(formatter.formatCellValue(cell)).append('|');
        }
        String line = sb.toString().toLowerCase();
        return line.contains("学号") || line.contains("姓名") || line.contains("sno");
    }

    private static int pick(Map<String, Integer> map, String... keys) {
        for (String key : keys) {
            Integer idx = map.get(key);
            if (idx != null) {
                return idx;
            }
        }
        return -1;
    }

    private static String cell(Row row, int index, DataFormatter formatter) {
        if (index < 0 || index >= row.getLastCellNum()) {
            return "";
        }
        Cell cell = row.getCell(index);
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell).trim();
    }
}
