package com.henu.exam.excel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** 成绩单 xlsx：带表头样式、冻结首行、列宽自适应。 */
public final class ScoreXlsxWriter {

    private ScoreXlsxWriter() {
    }

    public interface Column {
        String title();

        int width();
    }

    /**
     * @param columns 列定义
     * @param rows    每行数据（已按列顺序排好）
     * @param sheetName 工作表名
     * @param footer  表尾说明（可空）
     */
    public static byte[] write(List<String> columns, List<Integer> widths,
                               List<List<String>> rows, String sheetName, List<String> footer)
            throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet(safeSheetName(sheetName));

            CellStyle headStyle = workbook.createCellStyle();
            Font headFont = workbook.createFont();
            headFont.setBold(true);
            headFont.setColor(IndexedColors.WHITE.getIndex());
            headStyle.setFont(headFont);
            headStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headStyle.setAlignment(HorizontalAlignment.CENTER);
            headStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headStyle.setBorderBottom(BorderStyle.THIN);
            headStyle.setBorderTop(BorderStyle.THIN);
            headStyle.setBorderLeft(BorderStyle.THIN);
            headStyle.setBorderRight(BorderStyle.THIN);

            CellStyle bodyStyle = workbook.createCellStyle();
            bodyStyle.setBorderBottom(BorderStyle.HAIR);
            bodyStyle.setBorderTop(BorderStyle.HAIR);
            bodyStyle.setBorderLeft(BorderStyle.HAIR);
            bodyStyle.setBorderRight(BorderStyle.HAIR);
            bodyStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            Row head = sheet.createRow(0);
            head.setHeightInPoints(22);
            for (int i = 0; i < columns.size(); i++) {
                Cell cell = head.createCell(i);
                cell.setCellValue(columns.get(i));
                cell.setCellStyle(headStyle);
                sheet.setColumnWidth(i, widths.get(i) * 256);
            }

            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                List<String> values = rows.get(r);
                for (int c = 0; c < columns.size(); c++) {
                    Cell cell = row.createCell(c);
                    String v = c < values.size() && values.get(c) != null ? values.get(c) : "";
                    cell.setCellValue(v);
                    cell.setCellStyle(bodyStyle);
                }
            }

            sheet.createFreezePane(0, 1);
            if (!rows.isEmpty()) {
                sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(
                        0, rows.size(), 0, columns.size() - 1));
            }

            int footerRow = rows.size() + 2;
            if (footer != null) {
                for (String line : footer) {
                    Row row = sheet.createRow(footerRow++);
                    Cell cell = row.createCell(0);
                    cell.setCellValue(line);
                }
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    private static String safeSheetName(String raw) {
        String name = raw == null || raw.isBlank() ? "成绩单" : raw.trim();
        // Excel 限制：31 字符，不能含 : \ / ? * [ ]
        name = name.replaceAll("[\\\\/:*?\\[\\]]", "_");
        return name.length() > 31 ? name.substring(0, 31) : name;
    }
}
