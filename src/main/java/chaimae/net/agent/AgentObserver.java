package chaimae.net.agent;

import chaimae.net.model.TransactionEvent;

@FunctionalInterface
public interface AgentObserver {
    void onNotification(TransactionEvent event);
}
