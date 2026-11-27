package chaimae.net.tests;

import chaimae.net.model.*;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import static org.junit.jupiter.api.Assertions.*;

class TransactionTest {
    private Transaction.Builder valid() {
        return Transaction.builder().id("T1").date(LocalDate.of(2026, 11, 27))
                .amount("120.50").type(TransactionType.VENTE);
    }

    @Test
    void builderRenseigneLesQuatreProprietes() {
        var value = valid().build();
        assertEquals("T1", value.id());
        assertEquals(LocalDate.of(2026, 11, 27), value.date());
        assertEquals(new BigDecimal("120.50"), value.amount());
        assertEquals(TransactionType.VENTE, value.type());
        assertTrue(value.toString().contains("120.50"));
    }

    @Test
    void constructeurPriveEtChampsFinauxImposentLeBuilderEtLImmutabilite() {
        for (var constructor : Transaction.class.getDeclaredConstructors()) {
            assertTrue(Modifier.isPrivate(constructor.getModifiers()));
        }
        for (var field : Transaction.class.getDeclaredFields()) {
            if (!field.isSynthetic()) { assertTrue(Modifier.isFinal(field.getModifiers())); }
        }
    }

    @Test
    void reutiliserLeBuilderNeModifiePasLesTransactionsPrecedentes() {
        var builder = valid();
        var first = builder.build();
        var second = builder.id("T2").amount("20.25").type(TransactionType.ACHAT).build();
        assertEquals("T1", first.id());
        assertEquals(new BigDecimal("120.50"), first.amount());
        assertEquals("T2", second.id());
        assertNotSame(first, second);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void identifiantAbsentOuVideEstRefuse(String id) {
        assertThrows(RuntimeException.class, () -> valid().id(id).build());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-0.01"})
    void montantNonPositifEstRefuse(String amount) {
        assertThrows(IllegalArgumentException.class, () -> valid().amount(amount).build());
    }

    @Test
    void champsRequisEtMontantNonNumeriqueSontRefuses() {
        assertThrows(NullPointerException.class, () -> valid().date(null).build());
        assertThrows(NullPointerException.class, () -> valid().type(null).build());
        assertThrows(NullPointerException.class, () -> valid().amount((BigDecimal) null).build());
        assertThrows(NumberFormatException.class, () -> valid().amount("NaN"));
    }

    @Test
    void montantDecimalExactEtNormalisationDeLIdentifiant() {
        var value = valid().id(" T1 ").amount("0.10").build();
        assertEquals("T1", value.id());
        assertEquals(0, new BigDecimal("0.30").compareTo(value.amount().add(new BigDecimal("0.20"))));
    }

    @Test
    void evenementConserveLeNomEtLaTransactionEtValideSonContrat() {
        var tx = valid().build();
        var event = new TransactionEvent("Alice", tx);
        assertEquals("Alice", event.agentName());
        assertSame(tx, event.transaction());
        assertThrows(NullPointerException.class, () -> new TransactionEvent(null, tx));
        assertThrows(IllegalArgumentException.class, () -> new TransactionEvent(" ", tx));
        assertThrows(NullPointerException.class, () -> new TransactionEvent("Alice", null));
    }
}
