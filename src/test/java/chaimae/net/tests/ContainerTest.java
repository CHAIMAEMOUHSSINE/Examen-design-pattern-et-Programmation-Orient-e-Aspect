package chaimae.net.tests;

import chaimae.net.agent.*;
import chaimae.net.container.Container;
import chaimae.net.display.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ContainerTest extends AuthenticatedTest {
    @Test
    void singletonRetourneLaMemeInstanceMemeDepuisPlusieursThreads() throws Exception {
        var pool = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Container>> calls = List.of(Container::getInstance, Container::getInstance,
                    Container::getInstance, Container::getInstance);
            for (var result : pool.invokeAll(calls)) {
                assertSame(Container.getInstance(), result.get());
            }
        } finally { pool.shutdownNow(); }
    }

    @Test
    void ajoutRechercheSuppressionEtAbsence() {
        var container = Container.getInstance();
        var alice = new Agent("Alice");
        container.addAgent(alice);
        assertSame(alice, container.findAgent(" Alice ").orElseThrow());
        assertSame(alice, container.removeAgent("Alice").orElseThrow());
        assertTrue(container.findAgent("Alice").isEmpty());
        assertTrue(container.removeAgent("absent").isEmpty());
    }

    @Test
    void doublonDeNomNRemplacePasLAgentOriginal() {
        var container = Container.getInstance();
        var first = new Agent("Alice");
        container.addAgent(first);
        assertThrows(IllegalArgumentException.class, () -> container.addAgent(new Agent("Alice")));
        assertSame(first, container.findAgent("Alice").orElseThrow());
        assertThrows(UnsupportedOperationException.class, () -> container.agents().clear());
    }

    @Test
    void suppressionDeconnecteLesRelationsDansLesDeuxSens() {
        var container = Container.getInstance();
        var a = new Agent("A");
        var b = new Agent("B");
        a.subscribeTo(b);
        b.subscribeTo(a);
        container.addAgent(a);
        container.addAgent(b);
        container.removeAgent("A");
        assertEquals(0, a.observerCount());
        assertEquals(0, b.subscriptionCount());
        assertEquals(0, b.observerCount());
        assertTrue(container.findAgent("B").isPresent());
    }

    @Test
    void affichageEstDelegueAUnHDMIInterchangeable() {
        var container = Container.getInstance();
        container.addAgent(new Agent("Z"));
        container.addAgent(new Agent("A"));
        var screen = new AtomicReference<String>();
        container.connectDisplay(screen::set);
        container.display();
        assertTrue(screen.get().contains("2 agent(s)"));
        assertTrue(screen.get().indexOf("Agent A") < screen.get().indexOf("Agent Z"));
    }

    @Test
    void adaptateurVgaEtAfficheurHdmiReellementUtilises() {
        var container = Container.getInstance();
        container.addAgent(new Agent("Alice"));
        var bytes = new ByteArrayOutputStream();
        var output = new PrintStream(bytes);
        container.connectDisplay(new VgaHdmiAdapter(new VgaMonitor(output)));
        container.display();
        assertTrue(bytes.toString(StandardCharsets.UTF_8).contains("[VGA] Conteneur"));
        bytes.reset();
        container.connectDisplay(new HdmiScreen(output));
        container.display();
        assertTrue(bytes.toString(StandardCharsets.UTF_8).contains("[HDMI] Conteneur"));
        assertThrows(NullPointerException.class, () -> new VgaHdmiAdapter(null));
    }

    @Test
    void clearSupprimeLesAgentsEtLesSouscriptions() {
        var container = Container.getInstance();
        var a = new Agent("A");
        var b = new Agent("B");
        a.subscribeTo(b);
        container.addAgent(a);
        container.addAgent(b);
        container.clear();
        assertTrue(container.agents().isEmpty());
        assertEquals(0, a.subscriptionCount());
        assertEquals(0, b.observerCount());
    }

    @Test
    void entreesInvalidesSontRefusees() {
        var container = Container.getInstance();
        assertThrows(NullPointerException.class, () -> container.addAgent(null));
        assertThrows(NullPointerException.class, () -> container.connectDisplay(null));
        assertThrows(NullPointerException.class, () -> container.findAgent(null));
        assertThrows(IllegalArgumentException.class, () -> container.removeAgent(" "));
    }
}
