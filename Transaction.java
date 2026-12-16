import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class Transaction {
    private final int id;
    private final LocalDate date;
    private final TransactionType type;
    private final String category;
    private final String description;
    private final BigDecimal amount;

    public Transaction(int id, LocalDate date, TransactionType type,
                       String category, String description, BigDecimal amount) {
        this.id = id;
        this.date = date;
        this.type = type;
        this.category = sanitize(category).toUpperCase();
        this.description = sanitize(description);
        this.amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    private String sanitize(String input) {
        return input == null ? "" : input.trim().replace(",", ";");
    }

    public int getId() { return id; }
    public LocalDate getDate() { return date; }
    public TransactionType getType() { return type; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }

    public String toCsv() {
        return String.join(",",
                String.valueOf(id),
                date.toString(),
                type.name(),
                category,
                description,
                amount.toPlainString());
    }

    public static Transaction fromCsv(String line) {
        String[] parts = line.split(",", -1);
        if (parts.length != 6) {
            throw new IllegalArgumentException("Malformed CSV row: " + line);
        }
        return new Transaction(
                Integer.parseInt(parts[0]),
                LocalDate.parse(parts[1]),
                TransactionType.valueOf(parts[2]),
                parts[3],
                parts[4],
                new BigDecimal(parts[5])
        );
    }

    @Override
    public String toString() {
        return String.format("%-4d | %-10s | %-7s | %-14s | %10.2f | %s",
                id, date, type, category, amount, description);
    }
}