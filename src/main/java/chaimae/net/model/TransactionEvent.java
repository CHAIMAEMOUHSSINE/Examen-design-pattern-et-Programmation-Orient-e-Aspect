package chaimae.net.model;

import java.util.Objects;

public record TransactionEvent(String agentName, Transaction transaction) {
    public TransactionEvent {
        Objects.requireNonNull(agentName, "Nom de l'agent requis.");
        if (agentName.isBlank()) { throw new IllegalArgumentException("Nom vide."); }
        Objects.requireNonNull(transaction, "Transaction requise.");
    }
}
