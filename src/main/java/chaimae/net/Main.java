package chaimae.net;

import chaimae.net.agent.*;
import chaimae.net.aop.CacheAspect;
import chaimae.net.container.Container;
import chaimae.net.display.*;
import chaimae.net.model.*;
import chaimae.net.security.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import org.aspectj.lang.Aspects;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        var authentication = new AuthenticationService();
        char[] password = "Demo-2026!".toCharArray(); // Comptes fictifs, pas des secrets de production.
        var container = Container.getInstance();
        try {
            authentication.register("admin", password, Set.of("ADMIN"));
            authentication.register("lecteur", password, Set.of("READER"));
            try {
                container.findAgent("Alice");
            } catch (SecurityException error) {
                System.out.println("Anonyme : " + error.getMessage());
            }
            authentication.authenticate("admin", password);
            container.clear();
            var alice = new Agent("Alice");
            var bob = new Agent("Bob");
            var claire = new Agent("Claire");
            bob.setStrategy(new ScoringStrategy());
            claire.setStrategy(new HistoryStrategy());
            bob.subscribeTo(alice);
            claire.subscribeTo(alice);
            container.addAgent(alice);
            container.addAgent(bob);
            container.addAgent(claire);
            alice.addTransaction(transaction("T1", "120.50", TransactionType.VENTE));
            alice.addTransaction(transaction("T2", "20.25", TransactionType.ACHAT));
            System.out.println("Score Bob : " + bob.score());
            System.out.println("Historique Claire : " + claire.history().size());
            var cache = Aspects.aspectOf(CacheAspect.class);
            cache.clear();
            System.out.println("Maximum : " + alice.largestTransaction().orElseThrow());
            alice.largestTransaction();
            System.out.println("Cache apres deux lectures : " + cache.statistics());
            alice.addTransaction(transaction("T3", "250.00", TransactionType.ACHAT));
            System.out.println("Maximum apres ajout : " + alice.largestTransaction().orElseThrow());
            System.out.println("Cache apres invalidation : " + cache.statistics());
            container.connectDisplay(new VgaHdmiAdapter(new VgaMonitor()));
            container.display();
            authentication.authenticate("lecteur", password);
            System.out.println("Lecture autorisee : " + alice.largestTransaction().orElseThrow().id());
            try {
                alice.addTransaction(transaction("T4", "1.00", TransactionType.VENTE));
            } catch (SecurityException error) {
                System.out.println("Ecriture lecteur refusee : " + error.getMessage());
            }
        } finally {
            SecurityContext.logout();
            Arrays.fill(password, '\0');
        }
    }

    private static Transaction transaction(String id, String amount, TransactionType type) {
        return Transaction.builder().id(id).date(LocalDate.of(2026, 11, 27))
                .amount(amount).type(type).build();
    }
}
