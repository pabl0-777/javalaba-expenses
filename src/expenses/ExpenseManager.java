package expenses;

import java.time.LocalDate;
import java.util.*;

public class ExpenseManager {
    // Минимум 10 категорий трат по условию задания
    private static final List<String> DEFAULT_CATEGORIES = List.of(
            "Продукты",
            "Транспорт",
            "Жильё",
            "Коммунальные услуги",
            "Здоровье",
            "Одежда",
            "Образование",
            "Кафе и рестораны",
            "Развлечения",
            "Связь и интернет",
            "Прочее"
    );

    private final List<String> categories;
    private final List<Expense> expenses = new ArrayList<>();

    public ExpenseManager() {
        this.categories = new ArrayList<>(DEFAULT_CATEGORIES);
    }

    public List<String> getCategories() {
        return Collections.unmodifiableList(categories);
    }

    public List<Expense> getExpenses() {
        return Collections.unmodifiableList(expenses);
    }

    public void addExpense(LocalDate date, String category, double amount, String note) {
        String matchedCategory = findCategory(category)
                .orElseThrow(() -> new IllegalArgumentException("Неизвестная категория: " + category));
        expenses.add(new Expense(date, matchedCategory, amount, note));
    }

    /**
     * Подтягивает сегодняшние траты из существующих .xlsx-файлов,
     * избегая дублирования уже загруженных или введённых записей.
     */
    public void syncTodayFromExcel() {
        for (Expense loaded : ExcelExporter.loadTodayExpenses()) {
            findCategory(loaded.category()).ifPresent(matchedCategory -> {
                Expense normalized = new Expense(loaded.date(), matchedCategory, loaded.amount(), loaded.note());
                if (!expenses.contains(normalized)) {
                    expenses.add(normalized);
                }
            });
        }
    }

    public List<Expense> getExpensesByCategory(String category) {
        syncTodayFromExcel();
        String matchedCategory = findCategory(category)
                .orElseThrow(() -> new IllegalArgumentException("Неизвестная категория: " + category));
        return expenses.stream()
                .filter(e -> e.category().equals(matchedCategory))
                .toList();
    }

    public double getTotalSpent() {
        syncTodayFromExcel();
        return expenses.stream()
                .mapToDouble(Expense::amount)
                .sum();
    }

    public double getSpentByCategory(String category) {
        return getExpensesByCategory(category).stream()
                .mapToDouble(Expense::amount)
                .sum();
    }

    public Map<String, Double> getTotalsByCategory() {
        syncTodayFromExcel();
        Map<String, Double> result = new LinkedHashMap<>();
        for (String cat : categories) {
            result.put(cat, getSpentByCategory(cat));
        }
        return result;
    }

    public Map<String, Double> getPercentagesByCategory() {
        double total = getTotalSpent();
        Map<String, Double> percentages = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : getTotalsByCategory().entrySet()) {
            double pct = (total > 0) ? (entry.getValue() / total) * 100.0 : 0.0;
            percentages.put(entry.getKey(), pct);
        }
        return percentages;
    }

    private Optional<String> findCategory(String input) {
        if (input == null) return Optional.empty();
        String trimmed = input.trim();
        return categories.stream()
                .filter(c -> c.equalsIgnoreCase(trimmed))
                .findFirst();
    }
}