package com.seanglay.miniassetregister.export;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class ExcelWriter {

    private static final int COLUMN_WIDTH = 22 * 256;

    public byte[] write(List<Sheet> sheets) {
        try (SXSSFWorkbook workbook = new SXSSFWorkbook();
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle header = headerStyle(workbook);
            CellStyle date = dataStyle(workbook, "yyyy-mm-dd");
            CellStyle amount = dataStyle(workbook, "#,##0.00");
            for (Sheet sheet : sheets) {
                SXSSFSheet target = workbook.createSheet(sheet.getName());
                writeRow(target.createRow(0), List.copyOf(sheet.getHeaders()), header, date, amount);
                int index = 1;
                for (List<Object> values : sheet.getRows()) {
                    writeRow(target.createRow(index++), values, null, date, amount);
                }
                for (int column = 0; column < sheet.getHeaders().size(); column++) {
                    target.setColumnWidth(column, COLUMN_WIDTH);
                }
                target.createFreezePane(0, 1);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not write the Excel file", ex);
        }
    }

    private static void writeRow(Row row, List<?> values, CellStyle style, CellStyle date, CellStyle amount) {
        for (int column = 0; column < values.size(); column++) {
            Object value = values.get(column);
            if (value == null) {
                continue;
            }
            Cell cell = row.createCell(column);
            if (style != null) {
                cell.setCellStyle(style);
            }
            if (value instanceof LocalDate day) {
                cell.setCellValue(day);
                cell.setCellStyle(date);
            } else if (value instanceof BigDecimal number) {
                cell.setCellValue(number.doubleValue());
                cell.setCellStyle(amount);
            } else if (value instanceof Number number) {
                cell.setCellValue(number.doubleValue());
            } else {
                cell.setCellValue(value.toString());
            }
        }
    }

    private static CellStyle headerStyle(SXSSFWorkbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        return style;
    }

    private static CellStyle dataStyle(SXSSFWorkbook workbook, String format) {
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.createDataFormat().getFormat(format));
        return style;
    }
}
