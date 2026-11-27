package chaimae.net.container;

import chaimae.net.agent.Agent;
import chaimae.net.annotation.Log;
import chaimae.net.annotation.SecuredBy;
import chaimae.net.display.HDMI;
import chaimae.net.display.HdmiScreen;
import java.util.*;
import java.util.stream.Collectors;

public final class Container {
    private final HashMap<String, Agent> agents = new HashMap<>();
    private HDMI display = new HdmiScreen();

    private Container() {
    }

    private static final class Holder {
        private static final Container INSTANCE = new Container();
    }

    public static Container getInstance() { return Holder.INSTANCE; }

    @Log
    @SecuredBy(roles = {"ADMIN"})
    public synchronized void addAgent(Agent agent) {
        Objects.requireNonNull(agent, "Agent requis.");
        if (agents.putIfAbsent(agent.name(), agent) != null) {
            throw new IllegalArgumentException("Nom d'agent deja utilise.");
        }
    }

    @Log
    @SecuredBy(roles = {"ADMIN"})
    public Optional<Agent> removeAgent(String name) {
        Agent removed;
        synchronized (this) { removed = agents.remove(key(name)); }
        if (removed != null) { removed.disconnect(); }
        return Optional.ofNullable(removed);
    }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public synchronized Optional<Agent> findAgent(String name) {
        return Optional.ofNullable(agents.get(key(name)));
    }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public synchronized Map<String, Agent> agents() { return Map.copyOf(agents); }

    @SecuredBy(roles = {"ADMIN"})
    public synchronized void connectDisplay(HDMI display) {
        this.display = Objects.requireNonNull(display, "Afficheur HDMI requis.");
    }

    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public String describe() {
        Map<String, Agent> snapshot;
        synchronized (this) { snapshot = Map.copyOf(agents); }
        String details = snapshot.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getValue().describe()).collect(Collectors.joining(System.lineSeparator()));
        return "Conteneur : " + snapshot.size() + " agent(s)" + System.lineSeparator() + details;
    }

    @Log
    @SecuredBy(roles = {"ADMIN", "TRADER", "READER"})
    public void display() {
        HDMI selected;
        synchronized (this) { selected = display; }
        selected.display(describe());
    }

    @SecuredBy(roles = {"ADMIN"})
    public void clear() {
        List<Agent> removed;
        synchronized (this) {
            removed = List.copyOf(agents.values());
            agents.clear();
            display = new HdmiScreen();
        }
        removed.forEach(Agent::disconnect);
    }

    private static String key(String name) {
        String value = Objects.requireNonNull(name, "Nom requis.").strip();
        if (value.isEmpty()) { throw new IllegalArgumentException("Nom vide."); }
        return value;
    }
}
