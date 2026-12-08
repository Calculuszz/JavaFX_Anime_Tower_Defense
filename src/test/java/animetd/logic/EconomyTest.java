package animetd.logic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the money rules: never negative, cannot spend what you do not have.
 */
class EconomyTest {

    @Test
    @DisplayName("Example from the plan: 300 - 120 = 180, cannot afford 200, + 25 = 205")
    void planExample() {
        Economy wallet = new Economy(300);
        wallet.spend(120);
        assertEquals(180, wallet.getMoney());
        assertFalse(wallet.canAfford(200));
        wallet.earn(25);
        assertEquals(205, wallet.getMoney());
    }

    @Test
    @DisplayName("canAfford is true when money equals the cost exactly")
    void canAffordExact() {
        Economy wallet = new Economy(100);
        assertTrue(wallet.canAfford(100));
        assertFalse(wallet.canAfford(101));
    }

    @Test
    @DisplayName("Spending more than you have throws and keeps the money")
    void spendTooMuch() {
        Economy wallet = new Economy(50);
        assertThrows(IllegalStateException.class, () -> wallet.spend(51));
        assertEquals(50, wallet.getMoney());
    }

    @Test
    @DisplayName("Spending everything leaves exactly 0")
    void spendAll() {
        Economy wallet = new Economy(120);
        wallet.spend(120);
        assertEquals(0, wallet.getMoney());
    }

    @Test
    @DisplayName("Negative numbers are rejected everywhere")
    void negatives() {
        assertThrows(IllegalArgumentException.class, () -> new Economy(-1));
        Economy wallet = new Economy(10);
        assertThrows(IllegalArgumentException.class, () -> wallet.spend(-5));
        assertThrows(IllegalArgumentException.class, () -> wallet.earn(-5));
        assertThrows(IllegalArgumentException.class, () -> wallet.canAfford(-5));
        assertEquals(10, wallet.getMoney());
    }
}
