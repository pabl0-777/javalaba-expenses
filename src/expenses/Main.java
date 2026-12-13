package expenses;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        ExpenseManager manager = new ExpenseManager();
        SwingUtilities.invokeLater(() -> {
            ExpenseWindow window = new ExpenseWindow(manager);
            window.setVisible(true);
        });
    }
}