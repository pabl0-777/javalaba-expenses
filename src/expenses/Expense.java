package expenses;

import java.time.LocalDate;

public record Expense(LocalDate date, String category, double amount, String note) {
    public Expense {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Категория не может быть пустой.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма траты должна быть больше нуля.");
        }
        if (date == null) {
            date = LocalDate.now();
        }
        note = (note == null) ? "" : note.trim();
    }
}