package chaimae.net.agent;

import chaimae.net.model.TransactionEvent;
import chaimae.net.model.TransactionType;

public final class ScoringStrategy implements NotificationStrategy {
    @Override
    public void process(Agent receiver, TransactionEvent event) {
        var transaction = event.transaction();
        receiver.adjustScore(transaction.type() == TransactionType.VENTE
                ? transaction.amount() : transaction.amount().negate());
    }
}
