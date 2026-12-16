import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

public class FinanceManager {
    private static final Path DATA_FILE = Paths.get("transactions.csv");

    private final List<Transaction> transactions = new ArrayList<>();
    private final Map<String, BigDecimal> categoryBudgets = new HashMap<>();
    private int nextId = 1;

    public FinanceManager() {
        loadFromFile();
    }

    public Transaction addTransaction(LocalDate date, TransactionType type,
                                      String category, String description, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        Transaction transaction = new Transaction(nextId++, date, type, category, description, amount);
        transactions.add(transaction);
        saveToFile();
        return transaction;
    }

    public boolean deleteTransaction(int id) {
        boolean removed = transactions.removeIf(t -> t.getId() == id);
        if (removed) {
            saveToFile();
        }
        return removed;
    }

    public void setBudget(String category, BigDecimal limit) {
        if (limit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Budget limit must be greater than zero.");
        }
        categoryBudgets.put(category.trim().toUpperCase(), limit.setScale(2, RoundingMode.HALF_UP));
    }

    public Map<String, BigDecimal> getCategoryBudgets() {
        return Collections.unmodifiableMap(categoryBudgets);
    }

    public List<Transaction> getAllTransactions() {
        return transactions.stream()
                .sorted(Comparator.comparing(Transaction::getDate).reversed()
                        .thenComparing(Transaction::getId, Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }

    public List<Transaction> getTransactionsByMonth(YearMonth month) {
        return transactions.stream()
                .filter(t -> YearMonth.from(t.getDate()).equals(month))
                .sorted(Comparator.comparing(Transaction::getDate))
                .collect(Collectors.toList());
    }

    public BigDecimal getTotalByType(TransactionType type, List<Transaction> subset) {
        return subset.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalIncome() {
        return getTotalByType(TransactionType.INCOME, transactions);
    }

    public BigDecimal getTotalExpenses() {
        return getTotalByType(TransactionType.EXPENSE, transactions);
    }

    public BigDecimal getNetBalance() {
        return getTotalIncome().subtract(getTotalExpenses());
    }

    public Map<String, BigDecimal> getExpenseBreakdown(List<Transaction> subset) {
        Map<String, BigDecimal> breakdown = new TreeMap<>();
        for (Transaction t : subset) {
            if (t.getType() == TransactionType.EXPENSE) {
                breakdown.merge(t.getCategory(), t.getAmount(), BigDecimal::add);
            }
        }
        return breakdown;
    }

    public Optional<String> checkBudgetAlert(String category) {
        String key = category.trim().toUpperCase();
        BigDecimal limit = categoryBudgets.get(key);
        if (limit == null) {
            return Optional.empty();
        }
        BigDecimal spent = getExpenseBreakdown(transactions).getOrDefault(key, BigDecimal.ZERO);
        if (spent.compareTo(limit) > 0) {
            BigDecimal over = spent.subtract(limit);
            return Optional.of(String.format("ALERT: %s spending (%.2f) exceeded budget (%.2f) by %.2f",
                    key, spent, limit, over));
        }
        return Optional.empty();
    }

    public void saveToFile() {
        try (BufferedWriter writer = Files.newBufferedWriter(DATA_FILE)) {
            writer.write("id,date,type,category,description,amount");
            writer.newLine();
            for (Transaction t : transactions) {
                writer.write(t.toCsv());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Failed to save transactions: " + e.getMessage());
        }
    }

    private void loadFromFile() {
        if (!Files.exists(DATA_FILE)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(DATA_FILE);
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                if (!line.isEmpty()) {
                    Transaction t = Transaction.fromCsv(line);
                    transactions.add(t);
                    nextId = Math.max(nextId, t.getId() + 1);
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to load existing transactions: " + e.getMessage());
        }
    }
}