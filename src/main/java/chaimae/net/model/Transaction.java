package chaimae.net.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Immuable : seule une instance du Builder peut appeler le constructeur prive. */
public final class Transaction {
    private final String id;
    private final LocalDate date;
    private final BigDecimal amount;
    private final TransactionType type;

    private Transaction(Builder builder) {
        id = Objects.requireNonNull(builder.id, "Identifiant requis.").strip();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("Identifiant vide.");
        }
        date = Objects.requireNonNull(builder.date, "Date requise.");
        amount = Objects.requireNonNull(builder.amount, "Montant requis.");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Montant strictement positif requis.");
        }
        type = Objects.requireNonNull(builder.type, "Type requis.");
    }

    public static Builder builder() { return new Builder(); }
    public String id() { return id; }
    public LocalDate date() { return date; }
    public BigDecimal amount() { return amount; }
    public TransactionType type() { return type; }

    @Override
    public String toString() {
        return id + " | " + date + " | " + type + " | " + amount.toPlainString();
    }

    public static final class Builder {
        private String id;
        private LocalDate date;
        private BigDecimal amount;
        private TransactionType type;

        public Builder id(String id) { this.id = id; return this; }
        public Builder date(LocalDate date) { this.date = date; return this; }
        public Builder amount(BigDecimal amount) { this.amount = amount; return this; }
        public Builder amount(String amount) { return amount(new BigDecimal(amount)); }
        public Builder type(TransactionType type) { this.type = type; return this; }
        public Transaction build() { return new Transaction(this); }
    }
}
