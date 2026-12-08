package animetd.entity;

import animetd.entity.effect.BurnEffect;
import animetd.logic.GameState;
import animetd.logic.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the shield (first 3 hits blocked) and the new Enemy methods heal and onDeath.
 */
class ShieldEnemyTest {

    private final Path path = new Path(new double[][] {{0, 0}, {2000, 0}});

    @Test
    @DisplayName("The first 3 hits are blocked whatever the damage, the 4th hurts")
    void blocksThreeHits() {
        ShieldEnemy enemy = new ShieldEnemy(path);
        enemy.takeDamage(999);
        enemy.takeDamage(30);
        enemy.takeDamage(1);
        assertEquals(ShieldEnemy.HP, enemy.getHp());
        assertEquals(0, enemy.getShieldHits());
        enemy.takeDamage(30);
        assertEquals(ShieldEnemy.HP - 30, enemy.getHp());
    }

    @Test
    @DisplayName("The shield goes down one per hit, and negative damage still throws")
    void countsDown() {
        ShieldEnemy enemy = new ShieldEnemy(path);
        assertEquals(3, enemy.getShieldHits());
        enemy.takeDamage(10);
        assertEquals(2, enemy.getShieldHits());
        assertThrows(IllegalArgumentException.class, () -> enemy.takeDamage(-1));
        assertEquals(2, enemy.getShieldHits());
    }

    @Test
    @DisplayName("Burn ticks break the shield quickly (each tick is one hit)")
    void burnBreaksShield() {
        ShieldEnemy enemy = new ShieldEnemy(path);
        enemy.applyEffect(new BurnEffect(5, 3));     // 1 damage every 0.2 s
        for (int i = 0; i < 10; i++) {
            enemy.update(0.1);                       // 1 s: 5 ticks
        }
        assertEquals(0, enemy.getShieldHits());
        assertEquals(ShieldEnemy.HP - 2, enemy.getHp());
    }

    @Test
    @DisplayName("heal adds HP up to the maximum, never heals the dead, rejects negatives")
    void heal() {
        Enemy enemy = new NormalEnemy(path);
        enemy.takeDamage(30);
        enemy.heal(10);
        assertEquals(NormalEnemy.HP - 20, enemy.getHp());
        enemy.heal(500);
        assertEquals(NormalEnemy.HP, enemy.getHp());
        assertThrows(IllegalArgumentException.class, () -> enemy.heal(-1));
        enemy.takeDamage(NormalEnemy.HP);
        enemy.heal(50);
        assertTrue(enemy.isDead());
    }

    @Test
    @DisplayName("Normal enemies can be healed, the boss cannot, and onDeath does nothing by default")
    void defaults() {
        assertTrue(new NormalEnemy(path).canBeHealed());
        assertEquals(false, new BossEnemy(path).canBeHealed());
        GameState state = new GameState();
        new NormalEnemy(path).onDeath(state);
        assertTrue(state.getEnemies().isEmpty());
    }
}
