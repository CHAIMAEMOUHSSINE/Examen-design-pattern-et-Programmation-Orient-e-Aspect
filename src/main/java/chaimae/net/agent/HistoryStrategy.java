package chaimae.net.agent;

import chaimae.net.model.TransactionEvent;

/** Le nom historique HistotyStrategy de l'enonce est corrige en HistoryStrategy. */
public final class HistoryStrategy implements NotificationStrategy {
    @Override
    public void process(Agent receiver, TransactionEvent event) { receiver.remember(event); }
}
