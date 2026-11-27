package chaimae.net.agent;

import chaimae.net.model.TransactionEvent;

@FunctionalInterface
public interface NotificationStrategy {
    void process(Agent receiver, TransactionEvent event);
}
