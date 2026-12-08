package animetd.entity;

import animetd.logic.GameState;
import animetd.logic.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link HealerEnemy} cooldown rolling, range/target rules, and GameState integration.
 */
class HealerEnemyTest {

    private final Path path = new Path(new double[][] {{0, 0}, {2000, 0}});

    private static final class FixedRandom implements RandomGenerator {
        private double value;

        private FixedRandom(double value) {
            this.value = value;
        }

        @Override
        public long nextLong() {
            return 0L;
        }

        @Override
        public double nextDouble() {
            return value;
        }
    }

    @Test
    @DisplayName("Cooldown maps 0.0 -> 2s, 1.0 -> 9s, 0.5 -> 5.5s and is not ready early")
    void cooldownRolling() {
        assertEquals(2.0, new HealerEnemy(path, new FixedRandom(0.0)).getSkillCooldown(), 1e-9);
        assertEquals(9.0, new HealerEnemy(path, new FixedRandom(1.0)).getSkillCooldown(), 1e-9);

        HealerEnemy healer = new HealerEnemy(path, new FixedRandom(0.5));
        assertEquals(5.5, healer.getSkillCooldown(), 1e-9);
        assertFalse(healer.isSkillReady());
        assertThrows(IllegalStateException.class, () -> healer.useSkill(new GameState()));

        healer.update(5.4);
        assertFalse(healer.isSkillReady());
        healer.update(0.1);
        assertTrue(healer.isSkillReady());
    }

    @Test
    @DisplayName("Heals damaged Tank (+25) and Normal (+6) in range, capped at max HP")
    void healsAlliesInRange() {
        GameState state = new GameState();
        HealerEnemy healer = new HealerEnemy(path, new FixedRandom(0.0));
        TankEnemy tank = new TankEnemy(path);
        NormalEnemy normal = new NormalEnemy(path);
        tank.setDistanceTravelled(100);
        tank.takeDamage(100);
        normal.setDistanceTravelled(50);
        normal.takeDamage(3);

        state.spawnEnemy(healer);
        state.spawnEnemy(tank);
        state.spawnEnemy(normal);

        healer.update(2.0);
        healer.useSkill(state);

        assertEquals(TankEnemy.HP - 100 + 25, tank.getHp());
        assertEquals(NormalEnemy.HP, normal.getHp());
    }

    @Test
    @DisplayName("Skips itself, dead enemies, the boss, and enemies farther than 128 px")
    void skipsIneligibleTargets() {
        GameState state = new GameState();
        HealerEnemy healer = new HealerEnemy(path, new FixedRandom(0.0));
        healer.takeDamage(20);

        NormalEnemy dead = new NormalEnemy(path);
        dead.takeDamage(NormalEnemy.HP);

        BossEnemy boss = new BossEnemy(path);
        boss.takeDamage(100);

        NormalEnemy far = new NormalEnemy(path);
        far.setDistanceTravelled(300);
        far.takeDamage(20);

        state.spawnEnemy(healer);
        state.spawnEnemy(dead);
        state.spawnEnemy(boss);
        state.spawnEnemy(far);

        healer.update(2.0);
        healer.useSkill(state);

        assertEquals(HealerEnemy.HP - 20, healer.getHp());
        assertTrue(dead.isDead());
        assertEquals(BossEnemy.HP - 100, boss.getHp());
        assertEquals(NormalEnemy.HP - 20, far.getHp());
    }

    @Test
    @DisplayName("Re-rolls the cooldown after healing")
    void rerollsCooldownAfterHeal() {
        FixedRandom random = new FixedRandom(0.0);
        HealerEnemy healer = new HealerEnemy(path, random);
        GameState state = new GameState();
        state.spawnEnemy(healer);

        healer.update(2.0);
        assertTrue(healer.isSkillReady());

        random.value = 1.0;
        healer.useSkill(state);
        assertEquals(9.0, healer.getSkillCooldown(), 1e-9);
        assertFalse(healer.isSkillReady());
    }

    @Test
    @DisplayName("Inside GameState, the loop makes the healer heal without any extra call")
    void healsAutomaticallyInGameStateLoop() {
        GameState state = new GameState();
        HealerEnemy healer = new HealerEnemy(path, new FixedRandom(0.0));
        TankEnemy tank = new TankEnemy(path);
        tank.takeDamage(100);

        state.spawnEnemy(healer);
        state.spawnEnemy(tank);

        state.update(2.0);
        assertEquals(TankEnemy.HP - 100 + 25, tank.getHp());
    }
}
