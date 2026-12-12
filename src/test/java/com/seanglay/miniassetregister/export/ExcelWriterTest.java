package com.seanglay.miniassetregister.export;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ExcelWriterTest {

    @Test
    void writesKhmerTextNumbersDatesAndKeepsFormulasAsText() throws IOException {
        List<Object> values = Arrays.asList("ក្រសួងអប់រំ", "=1+1", new BigDecimal("12.50"),
                LocalDate.of(2024, 1, 15), null);

        byte[] file = new ExcelWriter()
                .write(List.of(new Sheet("Assets", List.of("A", "B", "C", "D", "E"), List.of(values))));

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            Row row = workbook.getSheet("Assets").getRow(1);
            assertThat(row.getCell(0).getStringCellValue()).isEqualTo("ក្រសួងអប់រំ");
            assertThat(row.getCell(1).getCellType()).isEqualTo(CellType.STRING);
            assertThat(row.getCell(2).getNumericCellValue()).isEqualTo(12.5);
            assertThat(row.getCell(3).getLocalDateTimeCellValue().toLocalDate()).isEqualTo(LocalDate.of(2024, 1, 15));
            assertThat(row.getCell(4)).isNull();
        }
    }
}
