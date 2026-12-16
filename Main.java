import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final FinanceManager manager = new FinanceManager();

    public static void main(String[] args) {
        System.out.println("=== Personal Finance & Expense Tracker ===");
        boolean running = true;

        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> recordTransaction(TransactionType.INCOME);
                case "2" -> recordTransaction(TransactionType.EXPENSE);
                case "3" -> printTransactions(manager.getAllTransactions());
                case "4" -> deleteTransaction();
                case "5" -> setCategoryBudget();
                case "6" -> printOverallSummary();
                case "7" -> printMonthlyReport();
                case "8" -> {
                    manager.saveToFile();
                    System.out.println("Data saved to transactions.csv. Exiting.");
                    running = false;
                }
                default -> System.out.println("Invalid option. Choose 1-8.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("""
                
                1. Add Income
                2. Add Expense
                3. View All Transactions
                4. Delete Transaction
                5. Set Category Budget
                6. View Overall Summary & Budgets
                7. View Monthly Report
                8. Save & Exit""");
        System.out.print("Select option: ");
    }

    private static void recordTransaction(TransactionType type) {
        try {
            LocalDate date = readDate("Date (YYYY-MM-DD, press Enter for today): ");
            System.out.print("Category (e.g., SALARY, FOOD, RENT, UTILITIES): ");
            String category = scanner.nextLine().trim();
            if (category.isEmpty()) {
                System.out.println("Category cannot be empty.");
                return;
            }
            System.out.print("Description: ");
            String description = scanner.nextLine().trim();

            BigDecimal amount = readAmount("Amount: ");
            Transaction saved = manager.addTransaction(date, type, category, description, amount);
            System.out.println("Recorded: " + saved);

            if (type == TransactionType.EXPENSE) {
                manager.checkBudgetAlert(category).ifPresent(System.out::println);
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void printTransactions(List<Transaction> list) {
        if (list.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }
        System.out.println("\nID   | Date       | Type    | Category       |     Amount | Description");
        System.out.println("-----+------------+---------+----------------+------------+--------------------");
        for (Transaction t : list) {
            System.out.println(t);
        }
    }

    private static void deleteTransaction() {
        System.out.print("Enter transaction ID to delete: ");
        try {
            int id = Integer.parseInt(scanner.nextLine().trim());
            boolean deleted = manager.deleteTransaction(id);
            System.out.println(deleted ? "Transaction deleted." : "Transaction ID not found.");
        } catch (NumberFormatException e) {
            System.out.println("Invalid ID.");
        }
    }

    private static void setCategoryBudget() {
        System.out.print("Expense category name: ");
        String category = scanner.nextLine().trim();
        if (category.isEmpty()) {
            System.out.println("Category cannot be empty.");
            return;
        }
        try {
            BigDecimal limit = readAmount("Budget limit: ");
            manager.setBudget(category, limit);
            System.out.printf("Budget set: %s -> %.2f%n", category.toUpperCase(), limit);
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void printOverallSummary() {
        System.out.println("\n--- Overall Financial Summary ---");
        System.out.printf("Total Income  : %10.2f%n", manager.getTotalIncome());
        System.out.printf("Total Expense : %10.2f%n", manager.getTotalExpenses());
        System.out.printf("Net Balance   : %10.2f%n", manager.getNetBalance());

        Map<String, BigDecimal> expenses = manager.getExpenseBreakdown(manager.getAllTransactions());
        Map<String, BigDecimal> budgets = manager.getCategoryBudgets();

        if (!expenses.isEmpty()) {
            System.out.println("\nExpenses by Category:");
            for (Map.Entry<String, BigDecimal> entry : expenses.entrySet()) {
                String cat = entry.getKey();
                BigDecimal spent = entry.getValue();
                BigDecimal limit = budgets.get(cat);
                if (limit != null) {
                    String status = spent.compareTo(limit) > 0 ? "OVER BUDGET" : "OK";
                    System.out.printf("  %-14s : %10.2f / %.2f [%s]%n", cat, spent, limit, status);
                } else {
                    System.out.printf("  %-14s : %10.2f%n", cat, spent);
                }
            }
        }
    }

    private static void printMonthlyReport() {
        System.out.print("Enter month (YYYY-MM, press Enter for current month): ");
        String input = scanner.nextLine().trim();
        YearMonth month;
        try {
            month = input.isEmpty() ? YearMonth.now() : YearMonth.parse(input);
        } catch (DateTimeParseException e) {
            System.out.println("Invalid month format. Use YYYY-MM.");
            return;
        }

        List<Transaction> monthly = manager.getTransactionsByMonth(month);
        BigDecimal income = manager.getTotalByType(TransactionType.INCOME, monthly);
        BigDecimal expense = manager.getTotalByType(TransactionType.EXPENSE, monthly);

        System.out.println("\n--- Report for " + month + " ---");
        System.out.printf("Income  : %10.2f%n", income);
        System.out.printf("Expense : %10.2f%n", expense);
        System.out.printf("Net     : %10.2f%n", income.subtract(expense));
        printTransactions(monthly);
    }

    private static LocalDate readDate(String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        if (input.isEmpty()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(input);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date format. Use YYYY-MM-DD.");
        }
    }

    private static BigDecimal readAmount(String prompt) {
        System.out.print(prompt);
        try {
            return new BigDecimal(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid numeric amount.");
        }
    }
}