package chaimae.net.tests;

import chaimae.net.agent.*;
import chaimae.net.model.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AgentTest extends AuthenticatedTest {
    @Test
    void nomEtTransactionsPropres() {
        var agent = new Agent(" Alice ");
        var tx = sale("T1", "12");
        agent.addTransaction(tx);
        assertEquals("Alice", agent.name());
        assertEquals(1, agent.transactions().size());
        assertSame(tx, agent.transactions().getFirst());
        assertEquals(1, agent.version());
        assertThrows(NullPointerException.class, () -> new Agent(null));
        assertThrows(IllegalArgumentException.class, () -> new Agent(" "));
    }

    @Test
    void evenementTransmetLeNomSourceEtLaTransactionAjoutee() {
        var source = new Agent("Alice");
        var observed = new AtomicReference<TransactionEvent>();
        source.addObserver(observed::set);
        var tx = sale("T1", "12");
        source.addTransaction(tx);
        assertEquals("Alice", observed.get().agentName());
        assertSame(tx, observed.get().transaction());
    }

    @Test
    void scoringAjouteLesVentesEtRetrancheLesAchats() {
        var source = new Agent("Alice");
        var observer = new Agent("Bob");
        observer.setStrategy(new ScoringStrategy());
        observer.subscribeTo(source);
        source.addTransaction(sale("V", "120.50"));
        source.addTransaction(transaction("A", "20.25", TransactionType.ACHAT));
        assertEquals(new BigDecimal("100.25"), observer.score());
        assertTrue(observer.transactions().isEmpty());
        assertTrue(observer.history().isEmpty());
        assertEquals(BigDecimal.ZERO, source.score());
    }

    @Test
    void historiqueConserveLesEvenementsSansCopierLesTransactionsPropres() {
        var source = new Agent("Alice");
        var observer = new Agent("Claire");
        observer.setStrategy(new HistoryStrategy());
        observer.subscribeTo(source);
        source.addTransaction(sale("V", "12"));
        assertEquals(1, observer.history().size());
        assertEquals("Alice", observer.history().getFirst().agentName());
        assertTrue(observer.transactions().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> observer.history().clear());
    }

    @Test
    void strategieParDefautEtChangementALExecution() {
        var source = new Agent("Alice");
        var observer = new Agent("Bob");
        var bytes = new ByteArrayOutputStream();
        observer.setStrategy(new DefaultStrategy(new PrintStream(bytes)));
        observer.subscribeTo(source);
        source.addTransaction(sale("T1", "5"));
        assertTrue(bytes.toString(StandardCharsets.UTF_8).contains("Bob recoit T1 de Alice"));
        assertEquals(BigDecimal.ZERO, observer.score());
        observer.setStrategy(new ScoringStrategy());
        source.addTransaction(sale("T2", "10"));
        observer.setStrategy(new HistoryStrategy());
        source.addTransaction(sale("T3", "20"));
        assertEquals(0, new BigDecimal("10").compareTo(observer.score()));
        assertEquals("T3", observer.history().getFirst().transaction().id());
        assertEquals(1, observer.history().size());
    }

    @Test
    void nouvelleStrategiePeutEtreAjouteeSansModifierLAgent() {
        var observer = new Agent("Bob");
        var custom = new AtomicReference<String>();
        observer.setStrategy((receiver, event) -> custom.set(receiver.name() + ":" + event.transaction().id()));
        observer.onNotification(new TransactionEvent("Alice", sale("T1", "5")));
        assertEquals("Bob:T1", custom.get());
    }

    @Test
    void doubleSouscriptionEstIdempotenteEtDesabonnementEstEffectif() {
        var source = new Agent("Alice");
        var observer = new Agent("Bob");
        observer.setStrategy(new HistoryStrategy());
        observer.subscribeTo(source);
        observer.subscribeTo(source);
        assertEquals(1, source.observerCount());
        assertEquals(1, observer.subscriptionCount());
        source.addTransaction(sale("T1", "5"));
        observer.unsubscribeFrom(source);
        observer.unsubscribeFrom(source);
        source.addTransaction(sale("T2", "6"));
        assertEquals(1, observer.history().size());
        assertEquals(0, source.observerCount());
        assertEquals(0, observer.subscriptionCount());
        assertThrows(IllegalArgumentException.class, () -> source.subscribeTo(source));
    }

    @Test
    void doublonDeTransactionEstRefuseAvantMutationEtNotification() {
        var source = new Agent("Alice");
        var calls = new AtomicInteger();
        source.addObserver(event -> calls.incrementAndGet());
        source.addTransaction(sale("T1", "5"));
        assertThrows(IllegalArgumentException.class, () -> source.addTransaction(sale("T1", "50")));
        assertEquals(1, source.version());
        assertEquals(1, source.transactions().size());
        assertEquals(1, calls.get());
    }

    @Test
    void maximumVideEtEgaliteDeMontant() {
        var agent = new Agent("Alice");
        assertTrue(agent.largestTransaction().isEmpty());
        var first = sale("T1", "10.0");
        agent.addTransaction(first);
        agent.addTransaction(sale("T2", "10.00"));
        assertSame(first, agent.largestTransaction().orElseThrow());
    }

    @Test
    void observateurDefaillantNEmpechePasLesAutres() {
        var agent = new Agent("Alice");
        var calls = new AtomicInteger();
        agent.addObserver(event -> { throw new IllegalStateException("panne"); });
        agent.addObserver(event -> calls.incrementAndGet());
        agent.addTransaction(sale("T1", "1"));
        assertEquals(1, calls.get());
        assertEquals(1, agent.transactions().size());
        assertEquals(java.util.List.of("IllegalStateException"), agent.notificationFailures());
    }

    @Test
    void souscriptionsCycliquesNeCreentPasDeCascade() {
        var a = new Agent("A");
        var b = new Agent("B");
        a.setStrategy(new HistoryStrategy());
        b.setStrategy(new HistoryStrategy());
        a.subscribeTo(b);
        b.subscribeTo(a);
        a.addTransaction(sale("T1", "1"));
        assertEquals(1, b.history().size());
        assertTrue(a.history().isEmpty());
        assertTrue(b.transactions().isEmpty());
        a.disconnect();
        assertEquals(0, a.observerCount());
        assertEquals(0, a.subscriptionCount());
        assertEquals(0, b.observerCount());
        assertEquals(0, b.subscriptionCount());
    }

    @Test
    void affichageEtCollectionsDefensives() {
        var agent = new Agent("Alice");
        agent.addTransaction(sale("T1", "12.50"));
        var bytes = new ByteArrayOutputStream();
        agent.display(new PrintStream(bytes));
        var text = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Alice") && text.contains("T1") && text.contains("12.50"));
        assertThrows(UnsupportedOperationException.class, () -> agent.transactions().clear());
        assertThrows(UnsupportedOperationException.class, () -> agent.notificationFailures().clear());
    }

    @Test
    void valeursNullesSontRefuseesSansModifierLEtat() {
        var agent = new Agent("Alice");
        assertThrows(NullPointerException.class, () -> agent.addTransaction(null));
        assertThrows(NullPointerException.class, () -> agent.setStrategy(null));
        assertThrows(NullPointerException.class, () -> agent.onNotification(null));
        assertThrows(NullPointerException.class, () -> agent.subscribeTo(null));
        assertThrows(NullPointerException.class, () -> agent.addObserver(null));
        assertEquals(0, agent.version());
    }
}
