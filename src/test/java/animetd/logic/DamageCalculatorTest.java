package animetd.logic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests the damage formula {@code max(1, round(damage * buff) - armor)}.
 */
class DamageCalculatorTest {

    @Test
    @DisplayName("Armor is subtracted from damage: 30 vs armor 10 = 20")
    void armorReducesDamage() {
        assertEquals(20, DamageCalculator.calculate(30, 1.0, 10));
    }

    @Test
    @DisplayName("A hit always does at least 1 damage, even against heavy armor")
    void minimumOne() {
        assertEquals(1, DamageCalculator.calculate(5, 1.0, 10));
        assertEquals(1, DamageCalculator.calculate(0, 1.0, 0));
    }

    @Test
    @DisplayName("The buff multiplies before armor and the result is rounded")
    void buffAndRounding() {
        assertEquals(30, DamageCalculator.calculate(20, 1.5, 0));
        assertEquals(17, DamageCalculator.calculate(15, 1.1, 0));   // 16.5 rounds to 17
        assertEquals(35, DamageCalculator.calculate(30, 1.5, 10));  // 45 - 10
    }

    @Test
    @DisplayName("Negative inputs are rejected")
    void rejectsNegatives() {
        assertThrows(IllegalArgumentException.class, () -> DamageCalculator.calculate(-1, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> DamageCalculator.calculate(1, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> DamageCalculator.calculate(1, 1, -1));
    }
}
