package animetd.entity.effect;

import animetd.entity.Enemy;
import animetd.entity.NormalEnemy;
import animetd.entity.TankEnemy;
import animetd.logic.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the timing and the effect of slow, burn and stun.
 */
class StatusEffectTest {

    private final Path path = new Path(new double[][] {{0, 0}, {1000, 0}});

    @Test
    @DisplayName("An effect expires once its duration has passed")
    void expires() {
        StatusEffect slow = new SlowEffect(0.3, 1.0);
        Enemy enemy = new NormalEnemy(path);
        assertFalse(slow.tick(enemy, 0.5));
        assertEquals(0.5, slow.getRemaining(), 1e-9);
        assertTrue(slow.tick(enemy, 0.5));
        assertTrue(slow.isExpired());
    }

    @Test
    @DisplayName("Burn 5 damage/second for 3 seconds deals 15 damage in total")
    void burnDealsDamagePerSecond() {
        Enemy enemy = new NormalEnemy(path);
        StatusEffect burn = new BurnEffect(5, 3);
        for (int i = 0; i < 12; i++) {
            burn.tick(enemy, 0.25);
        }
        assertEquals(NormalEnemy.HP - 15, enemy.getHp());
        assertTrue(burn.isExpired());
    }

    @Test
    @DisplayName("Burn keeps fractions, so tiny frames still add up to damage")
    void burnAccumulatesFractions() {
        Enemy enemy = new NormalEnemy(path);
        StatusEffect burn = new BurnEffect(5, 10);
        for (int i = 0; i < 100; i++) {
            burn.tick(enemy, 0.01);   // 100 frames of 0.01 s = 1 s
        }
        assertEquals(NormalEnemy.HP - 5, enemy.getHp());
    }

    @Test
    @DisplayName("Burn ignores armor")
    void burnIgnoresArmor() {
        Enemy tank = new TankEnemy(path);
        new BurnEffect(10, 1).tick(tank, 1.0);
        assertEquals(TankEnemy.HP - 10, tank.getHp());
    }

    @Test
    @DisplayName("Slow, stun and plain effects answer the speed questions differently")
    void hooks() {
        assertEquals(0.6, new SlowEffect(0.4, 1).getSpeedMultiplier(), 1e-9);
        assertFalse(new SlowEffect(0.4, 1).preventsMovement());
        assertTrue(new StunEffect(1).preventsMovement());
        assertEquals(1.0, new BurnEffect(1, 1).getSpeedMultiplier(), 1e-9);
    }

    @Test
    @DisplayName("Invalid durations and strengths are rejected")
    void rejectsBadValues() {
        assertThrows(IllegalArgumentException.class, () -> new StunEffect(0));
        assertThrows(IllegalArgumentException.class, () -> new SlowEffect(1.0, 1));
        assertThrows(IllegalArgumentException.class, () -> new SlowEffect(-0.1, 1));
        assertThrows(IllegalArgumentException.class, () -> new BurnEffect(0, 1));
    }
}
