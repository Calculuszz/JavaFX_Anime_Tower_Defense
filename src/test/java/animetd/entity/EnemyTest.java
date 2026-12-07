package animetd.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the HP rules shared by every enemy. {@link Enemy} is abstract, so the test uses a
 * tiny subclass that adds nothing.
 */
class EnemyTest {

    /** The smallest possible concrete enemy, only for testing. */
    private static final class Dummy extends Enemy {
        Dummy(int maxHp) {
            super(10, 20, "enemy/dummy", maxHp);
        }
    }

    @Test
    @DisplayName("Damage lowers HP and never goes below zero")
    void damageLowersHp() {
        Enemy enemy = new Dummy(50);
        enemy.takeDamage(20);
        assertEquals(30, enemy.getHp());
        assertFalse(enemy.isDead());
        enemy.takeDamage(999);
        assertEquals(0, enemy.getHp());
        assertTrue(enemy.isDead());
    }

    @Test
    @DisplayName("Negative damage and non-positive max HP are rejected")
    void rejectsBadValues() {
        assertThrows(IllegalArgumentException.class, () -> new Dummy(10).takeDamage(-1));
        assertThrows(IllegalArgumentException.class, () -> new Dummy(0));
    }

    @Test
    @DisplayName("An enemy is drawable at its position with its sprite key")
    void isRenderable() {
        Renderable r = new Dummy(10);
        assertEquals("enemy/dummy", r.getSpriteKey());
        assertEquals(10, r.getX());
        assertEquals(20, r.getY());
        assertEquals(0, r.getAnimationFrame());
    }
}
