package animetd.entity;

import animetd.entity.effect.SlowEffect;
import animetd.entity.effect.StunEffect;
import animetd.logic.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the rules every enemy shares: HP, walking, reaching the base and status effects.
 */
class EnemyTest {

    private static final double EPS = 1e-9;
    /** A straight road 1000 px long from (10, 20) to the right. */
    private final Path path = new Path(new double[][] {{10, 20}, {1010, 20}});

    @Test
    @DisplayName("Damage lowers HP and never goes below zero")
    void damageLowersHp() {
        Enemy enemy = new NormalEnemy(path);
        enemy.takeDamage(20);
        assertEquals(40, enemy.getHp());
        assertFalse(enemy.isDead());
        enemy.takeDamage(999);
        assertEquals(0, enemy.getHp());
        assertTrue(enemy.isDead());
    }

    @Test
    @DisplayName("Negative damage and a null path are rejected")
    void rejectsBadValues() {
        assertThrows(IllegalArgumentException.class, () -> new NormalEnemy(path).takeDamage(-1));
        assertThrows(IllegalArgumentException.class, () -> new NormalEnemy(null));
    }

    @Test
    @DisplayName("A new enemy stands at the start of the path and can be drawn")
    void startsAtPathStart() {
        Renderable r = new NormalEnemy(path);
        assertEquals("enemy/normal", r.getSpriteKey());
        assertEquals(10, r.getX(), EPS);
        assertEquals(20, r.getY(), EPS);
    }

    @Test
    @DisplayName("An enemy walks speed x dt pixels along the path")
    void walks() {
        Enemy enemy = new NormalEnemy(path);
        enemy.update(1.0);
        assertEquals(NormalEnemy.SPEED, enemy.getDistanceTravelled(), EPS);
        assertEquals(10 + NormalEnemy.SPEED, enemy.getX(), EPS);
    }

    @Test
    @DisplayName("Walking past the path length means the enemy reached the base")
    void reachesEnd() {
        Enemy enemy = new FastEnemy(path);
        assertFalse(enemy.reachedEnd());
        enemy.update(1000 / FastEnemy.SPEED + 0.1);
        assertTrue(enemy.reachedEnd());
        assertEquals(1010, enemy.getX(), EPS);
    }

    @Test
    @DisplayName("Slow 40% turns speed 70 into 42, and the speed comes back after it expires")
    void slowAndRestore() {
        Enemy enemy = new NormalEnemy(path);
        enemy.applyEffect(new SlowEffect(0.4, 2));
        assertEquals(42, enemy.getEffectiveSpeed(), EPS);
        enemy.update(1.0);
        assertEquals(42, enemy.getDistanceTravelled(), EPS);
        enemy.update(1.0);
        assertTrue(enemy.getEffects().isEmpty());
        assertEquals(NormalEnemy.SPEED, enemy.getEffectiveSpeed(), EPS);
    }

    @Test
    @DisplayName("Applying the same effect type again refreshes it instead of stacking")
    void sameEffectRefreshes() {
        Enemy enemy = new NormalEnemy(path);
        enemy.applyEffect(new SlowEffect(0.2, 1));
        enemy.applyEffect(new SlowEffect(0.5, 3));
        assertEquals(1, enemy.getEffects().size());
        assertEquals(35, enemy.getEffectiveSpeed(), EPS);
    }

    @Test
    @DisplayName("A stunned enemy does not move until the stun ends")
    void stunStopsMovement() {
        Enemy enemy = new NormalEnemy(path);
        enemy.applyEffect(new StunEffect(2));
        assertTrue(enemy.isStunned());
        assertEquals(0, enemy.getEffectiveSpeed(), EPS);
        enemy.update(0.5);
        enemy.update(0.5);
        assertEquals(0, enemy.getDistanceTravelled(), EPS);
        enemy.update(2.0);
        assertFalse(enemy.isStunned());
        enemy.update(1.0);
        assertTrue(enemy.getDistanceTravelled() > 0);
    }

    @Test
    @DisplayName("A dead enemy stops moving")
    void deadDoesNotMove() {
        Enemy enemy = new NormalEnemy(path);
        enemy.takeDamage(NormalEnemy.HP);
        enemy.update(1.0);
        assertEquals(0, enemy.getDistanceTravelled(), EPS);
    }

    @Test
    @DisplayName("Each enemy type reports its own stats, and only flyers fly")
    void enemyTypes() {
        Enemy tank = new TankEnemy(path);
        assertEquals(TankEnemy.ARMOR, tank.getArmor());
        assertEquals(TankEnemy.HP, tank.getMaxHp());
        assertEquals(TankEnemy.BASE_DAMAGE, tank.getBaseDamage());
        assertFalse(tank.isFlying());
        assertTrue(new FlyingEnemy(path).isFlying());
        assertEquals(FastEnemy.REWARD, new FastEnemy(path).getReward());
    }
}
