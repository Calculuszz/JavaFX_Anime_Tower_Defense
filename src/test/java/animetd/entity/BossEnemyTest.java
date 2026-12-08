package animetd.entity;

import animetd.entity.effect.SlowEffect;
import animetd.entity.effect.StunEffect;
import animetd.logic.GameState;
import animetd.logic.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests what makes the boss special: stun immunity and the summon skill.
 */
class BossEnemyTest {

    private static final double EPS = 1e-9;
    private final Path path = new Path(new double[][] {{0, 0}, {2000, 0}});

    @Test
    @DisplayName("The boss ignores stun but can still be slowed")
    void ignoresStun() {
        BossEnemy boss = new BossEnemy(path);
        boss.applyEffect(new StunEffect(5));
        assertFalse(boss.isStunned());
        assertTrue(boss.getEffects().isEmpty());
        boss.applyEffect(new SlowEffect(0.5, 5));
        assertEquals(BossEnemy.SPEED * 0.5, boss.getEffectiveSpeed(), EPS);
    }

    @Test
    @DisplayName("The boss uses skills but is not an Attacker")
    void interfaces() {
        Object boss = new BossEnemy(path);
        assertTrue(boss instanceof SkillUser);
        assertFalse(boss instanceof Attacker);
    }

    @Test
    @DisplayName("The summon is on cooldown at first and throws if used too early")
    void cooldownAtStart() {
        BossEnemy boss = new BossEnemy(path);
        assertFalse(boss.isSkillReady());
        assertThrows(IllegalStateException.class, () -> boss.useSkill(new GameState()));
    }

    @Test
    @DisplayName("When ready, the summon adds minions at the boss's position and restarts")
    void summonsMinions() {
        BossEnemy boss = new BossEnemy(path);
        boss.update(BossEnemy.SKILL_COOLDOWN);
        assertTrue(boss.isSkillReady());

        GameState state = new GameState();
        boss.useSkill(state);
        assertEquals(BossEnemy.MINIONS_PER_SUMMON, state.getEnemies().size());
        for (Enemy minion : state.getEnemies()) {
            assertInstanceOf(NormalEnemy.class, minion);
            assertEquals(boss.getDistanceTravelled(), minion.getDistanceTravelled(), EPS);
            assertEquals(boss.getX(), minion.getX(), EPS);
        }
        assertFalse(boss.isSkillReady());
    }
}
