package chaimae.net.agent;

import chaimae.net.model.TransactionEvent;
import java.io.PrintStream;
import java.util.Objects;

/** Strategie par defaut : afficher la notification, sans modifier le score ou l'historique. */
public final class DefaultStrategy implements NotificationStrategy {
    private final PrintStream output;

    public DefaultStrategy() { this(System.out); }
    public DefaultStrategy(PrintStream output) { this.output = Objects.requireNonNull(output); }

    @Override
    public void process(Agent receiver, TransactionEvent event) {
        output.println(receiver.name() + " recoit " + event.transaction().id() + " de " + event.agentName());
    }
}
