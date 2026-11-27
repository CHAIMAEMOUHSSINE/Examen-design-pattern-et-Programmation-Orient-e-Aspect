package chaimae.net.agent;

import chaimae.net.annotation.Cachable;
import chaimae.net.annotation.Log;
import chaimae.net.annotation.SecuredBy;
import chaimae.net.cache.Versioned;
import chaimae.net.model.Transaction;
import chaimae.net.model.TransactionEvent;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.util.*;

public final class Agent implements AgentObserver, Versioned {
    private static final Object RELATIONS = new Object();
    private final String name;
    private final LinkedHashMap<String, Transaction> transactions = new LinkedHashMap<>();
    private final Set<AgentObserver> observers = new LinkedHashSet<>();
    private final Set<Agent> subscriptions = new LinkedHashSet<>();
    private final List<TransactionEvent> history = new ArrayList<>();
    private final List<String> notificationFailures = new ArrayList<>();
    private NotificationStrategy strategy = new DefaultStrategy();
    private BigDecimal score = BigDecimal.ZERO;
    private long version;

    public Agent(String name) {
        this.name = Objects.requireNonNull(name, "Nom requis.").strip();
        if (this.name.isEmpty()) { throw new IllegalArgumentException("Nom vide."); }
    }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public String name() { return name; }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public synchronized List<Transaction> transactions() { return List.copyOf(transactions.values()); }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public synchronized BigDecimal score() { return score; }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public synchronized List<TransactionEvent> history() { return List.copyOf(history); }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public synchronized List<String> notificationFailures() { return List.copyOf(notificationFailures); }

    @Override
    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public synchronized long version() { return version; }

    @Log
    @SecuredBy(roles = {"ADMIN", "TRADER"})
    public void addTransaction(Transaction transaction) {
        Objects.requireNonNull(transaction, "Transaction requise.");
        synchronized (this) {
            if (transactions.containsKey(transaction.id())) {
                throw new IllegalArgumentException("Identifiant de transaction deja present.");
            }
            transactions.put(transaction.id(), transaction);
            version++;
        }
        List<AgentObserver> recipients;
        synchronized (RELATIONS) { recipients = List.copyOf(observers); }
        var event = new TransactionEvent(name, transaction);
        for (AgentObserver observer : recipients) {
            try {
                observer.onNotification(event);
            } catch (RuntimeException error) {
                synchronized (this) { notificationFailures.add(error.getClass().getSimpleName()); }
            }
        }
    }

    @Log
    @Cachable
    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public synchronized Optional<Transaction> largestTransaction() {
        Transaction best = null;
        for (Transaction transaction : transactions.values()) {
            if (best == null || transaction.amount().compareTo(best.amount()) > 0) {
                best = transaction;
            }
        }
        return Optional.ofNullable(best);
    }

    @SecuredBy(roles = {"ADMIN", "TRADER"})
    public synchronized void setStrategy(NotificationStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "Strategie requise.");
    }

    @Override
    @SecuredBy(roles = {"ADMIN", "TRADER"})
    public void onNotification(TransactionEvent event) {
        Objects.requireNonNull(event, "Evenement requis.");
        NotificationStrategy selected;
        synchronized (this) { selected = strategy; }
        selected.process(this, event);
    }

    // Accessibles aux strategies du meme package, pas a l'API publique du modele.
    synchronized void adjustScore(BigDecimal difference) { score = score.add(difference); }
    synchronized void remember(TransactionEvent event) { history.add(event); }

    @SecuredBy(roles = {"ADMIN", "TRADER"})
    public void subscribeTo(Agent source) { Objects.requireNonNull(source).addObserver(this); }

    @SecuredBy(roles = {"ADMIN", "TRADER"})
    public void unsubscribeFrom(Agent source) { Objects.requireNonNull(source).removeObserver(this); }

    @SecuredBy(roles = {"ADMIN", "TRADER"})
    public void addObserver(AgentObserver observer) {
        Objects.requireNonNull(observer);
        if (observer == this) { throw new IllegalArgumentException("Auto-souscription interdite."); }
        synchronized (RELATIONS) {
            observers.add(observer);
            if (observer instanceof Agent agent) { agent.subscriptions.add(this); }
        }
    }

    @SecuredBy(roles = {"ADMIN", "TRADER"})
    public void removeObserver(AgentObserver observer) {
        Objects.requireNonNull(observer);
        synchronized (RELATIONS) {
            observers.remove(observer);
            if (observer instanceof Agent agent) { agent.subscriptions.remove(this); }
        }
    }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public int observerCount() { synchronized (RELATIONS) { return observers.size(); } }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public int subscriptionCount() { synchronized (RELATIONS) { return subscriptions.size(); } }

    @SecuredBy(roles = {"ADMIN", "TRADER"})
    public void disconnect() {
        synchronized (RELATIONS) {
            for (Agent source : subscriptions) { source.observers.remove(this); }
            for (AgentObserver observer : observers) {
                if (observer instanceof Agent agent) { agent.subscriptions.remove(this); }
            }
            subscriptions.clear();
            observers.clear();
        }
    }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public synchronized String describe() {
        var text = new StringBuilder("Agent ").append(name).append(" | score=").append(score.toPlainString());
        for (Transaction transaction : transactions.values()) {
            text.append(System.lineSeparator()).append("  ").append(transaction);
        }
        return text.toString();
    }

    @Log
    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public void display(PrintStream output) { Objects.requireNonNull(output).println(describe()); }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public void display() { display(System.out); }
}
