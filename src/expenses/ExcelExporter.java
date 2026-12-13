package expenses;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class ExcelExporter {

    private static final String[] EXPECTED_HEADERS = {"Дата", "Категория", "Сумма", "Комментарий"};

    public static Path exportExpenses(List<Expense> expenses, String fileName) throws IOException {
        String safeName = fileName.endsWith(".xlsx") ? fileName : fileName + ".xlsx";
        Path outputPath = Path.of(safeName);

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Траты");

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < EXPECTED_HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(EXPECTED_HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            double sum = 0.0;
            for (Expense expense : expenses) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(expense.date().toString());
                row.createCell(1).setCellValue(expense.category());
                row.createCell(2).setCellValue(expense.amount());
                row.createCell(3).setCellValue(expense.note());
                sum += expense.amount();
            }

            Row totalRow = sheet.createRow(rowIdx);
            Cell totalLabelCell = totalRow.createCell(1);
            totalLabelCell.setCellValue("Итого:");
            totalLabelCell.setCellStyle(headerStyle);

            Cell totalValueCell = totalRow.createCell(2);
            totalValueCell.setCellValue(sum);
            totalValueCell.setCellStyle(headerStyle);

            for (int i = 0; i < EXPECTED_HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream fos = new FileOutputStream(outputPath.toFile())) {
                workbook.write(fos);
            }
        }
        return outputPath;
    }

    /**
     * Считывает и проверяет сегодняшние записи из подходящих .xlsx-файлов
     * в рабочей директории проекта.
     */
    public static List<Expense> loadTodayExpenses() {
        List<Expense> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        DataFormatter formatter = new DataFormatter();

        try (Stream<Path> files = Files.list(Path.of("."))) {
            List<Path> xlsxFiles = files
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString();
                        return name.endsWith(".xlsx") && !name.startsWith("~$");
                    })
                    .toList();

            for (Path file : xlsxFiles) {
                String fileName = file.getFileName().toString();
                try (FileInputStream fis = new FileInputStream(file.toFile());
                     Workbook workbook = new XSSFWorkbook(fis)) {

                    Sheet sheet = workbook.getSheetAt(0);
                    if (sheet == null || sheet.getPhysicalNumberOfRows() < 2) {
                        continue;
                    }

                    if (!hasValidHeader(sheet.getRow(0), formatter)) {
                        System.err.println("Предупреждение: пропущен файл \"" + fileName + "\" — неверная шапка таблицы.");
                        continue;
                    }

                    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                        Row row = sheet.getRow(r);
                        if (row == null) continue;

                        String dateText = formatter.formatCellValue(row.getCell(0)).trim();
                        String category = formatter.formatCellValue(row.getCell(1)).trim();
                        String amountRaw = formatter.formatCellValue(row.getCell(2)).trim();
                        String note = formatter.formatCellValue(row.getCell(3)).trim();

                        // Пропускаем полностью пустые строки и строку "Итого:"
                        if (dateText.isEmpty() && category.isEmpty() && amountRaw.isEmpty()) {
                            continue;
                        }
                        if ("Итого:".equalsIgnoreCase(category) || "Итого".equalsIgnoreCase(category)) {
                            continue;
                        }

                        LocalDate date;
                        try {
                            date = LocalDate.parse(dateText);
                        } catch (DateTimeParseException e) {
                            System.err.println("Предупреждение [" + fileName + ", строка " + (r + 1)
                                    + "]: некорректная дата \"" + dateText + "\".");
                            continue;
                        }

                        if (!date.equals(today)) {
                            continue;
                        }

                        if (category.isEmpty()) {
                            System.err.println("Предупреждение [" + fileName + ", строка " + (r + 1)
                                    + "]: пустая категория.");
                            continue;
                        }

                        Double amount = parseAmount(row.getCell(2), amountRaw, formatter);
                        if (amount == null || !Double.isFinite(amount) || amount <= 0) {
                            System.err.println("Предупреждение [" + fileName + ", строка " + (r + 1)
                                    + "]: некорректная сумма \"" + amountRaw + "\".");
                            continue;
                        }

                        result.add(new Expense(date, category, amount, note));
                    }
                } catch (Exception ex) {
                    System.err.println("Предупреждение: не удалось прочитать файл \"" + fileName
                            + "\" (" + ex.getMessage() + ").");
                }
            }
        } catch (IOException ex) {
            System.err.println("Ошибка при сканировании папки файлов: " + ex.getMessage());
        }

        return result;
    }

    private static boolean hasValidHeader(Row header, DataFormatter formatter) {
        if (header == null) return false;
        for (int i = 0; i < EXPECTED_HEADERS.length; i++) {
            String actual = formatter.formatCellValue(header.getCell(i)).trim();
            if (!EXPECTED_HEADERS[i].equalsIgnoreCase(actual)) {
                return false;
            }
        }
        return true;
    }

    private static Double parseAmount(Cell cell, String rawText, DataFormatter formatter) {
        if (cell != null && cell.getCellType() == CellType.NUMERIC) {
            return cell.getNumericCellValue();
        }
        if (cell != null && cell.getCellType() == CellType.FORMULA) {
            try {
                return cell.getNumericCellValue();
            } catch (Exception ignored) {
                String evaluated = formatter.formatCellValue(cell).trim().replace(',', '.').replace(" ", "");
                return parseDoubleSafe(evaluated);
            }
        }
        String normalized = rawText.replace(',', '.').replace(" ", "");
        return parseDoubleSafe(normalized);
    }

    private static Double parseDoubleSafe(String value) {
        if (value.isEmpty()) return null;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}