package expenses;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ExpenseWindow extends JFrame {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    private final ExpenseManager manager;
    private final JComboBox<String> categoryBox;
    private final JTextField amountField;
    private final JTextField dateField;
    private final JTextField noteField;
    private final JTextField fileNameField;
    private final JTextArea outputArea;

    public ExpenseWindow(ExpenseManager manager) {
        super("Учёт личных трат (Java 16 + Apache POI)");
        this.manager = manager;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(820, 600);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        setContentPane(root);

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        // Блок добавления траты
        JPanel formPanel = new JPanel(new GridLayout(2, 4, 8, 8));
        formPanel.setBorder(BorderFactory.createTitledBorder("Новая трата"));

        categoryBox = new JComboBox<>(manager.getCategories().toArray(new String[0]));
        amountField = new JTextField();
        dateField = new JTextField(LocalDate.now().format(DATE_FORMATTER));
        noteField = new JTextField();

        formPanel.add(new JLabel("Категория:"));
        formPanel.add(new JLabel("Сумма:"));
        formPanel.add(new JLabel("Дата (ГГГГ-ММ-ДД):"));
        formPanel.add(new JLabel("Комментарий:"));

        formPanel.add(categoryBox);
        formPanel.add(amountField);
        formPanel.add(dateField);
        formPanel.add(noteField);

        // Блок кнопок действий и имени файла
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        actionPanel.setBorder(BorderFactory.createTitledBorder("Действия и экспорт"));

        JButton addButton = new JButton("Добавить трату");
        JButton totalStatsButton = new JButton("Общая статистика");
        JButton categoryStatsButton = new JButton("По категории");

        fileNameField = new JTextField("all_expenses.xlsx", 16);
        JButton exportAllButton = new JButton("Экспорт всех (.xlsx)");
        JButton exportCategoryButton = new JButton("Экспорт категории (.xlsx)");
        JButton clearButton = new JButton("Очистить вывод");

        actionPanel.add(addButton);
        actionPanel.add(totalStatsButton);
        actionPanel.add(categoryStatsButton);
        actionPanel.add(new JLabel("Файл:"));
        actionPanel.add(fileNameField);
        actionPanel.add(exportAllButton);
        actionPanel.add(exportCategoryButton);
        actionPanel.add(clearButton);

        topPanel.add(formPanel);
        topPanel.add(Box.createVerticalStrut(6));
        topPanel.add(actionPanel);

        // Окно вывода прямо внутри главного окна
        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        outputArea.setMargin(new Insets(8, 8, 8, 8));

        JScrollPane scrollPane = new JScrollPane(outputArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Окно вывода"));

        root.add(topPanel, BorderLayout.NORTH);
        root.add(scrollPane, BorderLayout.CENTER);

        // Обработчики кнопок
        addButton.addActionListener(e -> handleAddExpense());
        totalStatsButton.addActionListener(e -> showTotalStatistics());
        categoryStatsButton.addActionListener(e -> showCategoryStatistics());
        exportAllButton.addActionListener(e -> handleExportAll());
        exportCategoryButton.addActionListener(e -> handleExportCategory());
        clearButton.addActionListener(e -> outputArea.setText(""));

        // При открытии сразу подтягиваем сегодняшние траты из .xlsx и показываем статистику
        showTotalStatistics();
    }

    private void handleAddExpense() {
        String category = (String) categoryBox.getSelectedItem();
        String amountRaw = amountField.getText().trim().replace(',', '.');
        String dateRaw = dateField.getText().trim();
        String note = noteField.getText().trim();

        if (amountRaw.isEmpty()) {
            appendLine("Ошибка: введите сумму траты.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountRaw);
        } catch (NumberFormatException ex) {
            appendLine("Ошибка: некорректная сумма \"" + amountField.getText().trim() + "\".");
            return;
        }

        LocalDate date;
        try {
            date = dateRaw.isEmpty() ? LocalDate.now() : LocalDate.parse(dateRaw, DATE_FORMATTER);
        } catch (DateTimeParseException ex) {
            appendLine("Ошибка: введите дату в формате ГГГГ-ММ-ДД или оставьте поле пустым.");
            return;
        }

        try {
            manager.addExpense(date, category, amount, note);
            amountField.setText("");
            noteField.setText("");
            if (dateRaw.isEmpty()) {
                dateField.setText(LocalDate.now().format(DATE_FORMATTER));
            }
            appendLine(String.format(Locale.ROOT,
                    "Добавлено: [%s] %s — %.2f (%s)", date, category, amount, note));
        } catch (IllegalArgumentException ex) {
            appendLine("Ошибка: " + ex.getMessage());
        }
    }

    private void showTotalStatistics() {
        double total = manager.getTotalSpent();
        Map<String, Double> totals = manager.getTotalsByCategory();
        Map<String, Double> percentages = manager.getPercentagesByCategory();

        StringBuilder sb = new StringBuilder();
        sb.append("=== ОБЩАЯ СТАТИСТИКА (включая сегодняшние .xlsx) ===\n");
        sb.append(String.format("Всего потрачено: %.2f%n", total));
        sb.append("По категориям:\n");

        for (String cat : manager.getCategories()) {
            double catSum = totals.getOrDefault(cat, 0.0);
            double pct = percentages.getOrDefault(cat, 0.0);
            sb.append(String.format("- %-22s : %10.2f (%6.2f%%)%n", cat, catSum, pct));
        }
        sb.append("\n");
        outputArea.setText(sb.toString());
    }

    private void showCategoryStatistics() {
        String category = (String) categoryBox.getSelectedItem();
        List<Expense> items = manager.getExpensesByCategory(category);
        double catSum = manager.getSpentByCategory(category);
        double total = manager.getTotalSpent();
        double pct = (total > 0) ? (catSum / total) * 100.0 : 0.0;

        StringBuilder sb = new StringBuilder();
        sb.append("=== СТАТИСТИКА ПО КАТЕГОРИИ: ").append(category).append(" ===\n");
        sb.append(String.format("Сумма по категории: %.2f (%.2f%% от общих трат)%n", catSum, pct));
        sb.append("Записей найдено: ").append(items.size()).append("\n");

        if (items.isEmpty()) {
            sb.append("Записей в этой категории пока нет.\n");
        } else {
            for (Expense item : items) {
                String comment = item.note().isEmpty() ? "без комментария" : item.note();
                sb.append(String.format("  • %s | %.2f | %s%n", item.date(), item.amount(), comment));
            }
        }
        sb.append("\n");
        outputArea.setText(sb.toString());
    }

    private void handleExportAll() {
        manager.syncTodayFromExcel();
        String rawName = fileNameField.getText().trim();
        String fileName = rawName.isEmpty() ? "all_expenses.xlsx" : rawName;

        try {
            Path saved = ExcelExporter.exportExpenses(manager.getExpenses(), fileName);
            appendLine("Экспортированы все траты в: " + saved.toAbsolutePath());
        } catch (IOException ex) {
            appendLine("Ошибка экспорта: " + ex.getMessage());
        }
    }

    private void handleExportCategory() {
        String category = (String) categoryBox.getSelectedItem();
        List<Expense> items = manager.getExpensesByCategory(category);
        String rawName = fileNameField.getText().trim();
        String safeCategory = category.toLowerCase().replaceAll("[^a-zа-яё0-9_-]+", "_");
        String fileName = (rawName.isEmpty() || rawName.equals("all_expenses.xlsx"))
                ? safeCategory + "_expenses.xlsx"
                : rawName;

        try {
            Path saved = ExcelExporter.exportExpenses(items, fileName);
            appendLine("Экспортирована категория \"" + category + "\" в: " + saved.toAbsolutePath());
        } catch (IOException ex) {
            appendLine("Ошибка экспорта: " + ex.getMessage());
        }
    }

    private void appendLine(String text) {
        outputArea.append(text + "\n");
        outputArea.setCaretPosition(outputArea.getDocument().getLength());
    }
}