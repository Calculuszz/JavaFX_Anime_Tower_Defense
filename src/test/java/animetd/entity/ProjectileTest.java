package animetd.entity;

import animetd.logic.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that a projectile flies towards its target and deals damage on arrival.
 */
class ProjectileTest {

    private static final double EPS = 1e-9;
    private final Path path = new Path(new double[][] {{100, 0}, {1000, 0}});

    @Test
    @DisplayName("A projectile moves speed x dt towards its target before hitting")
    void movesTowardsTarget() {
        Enemy target = new NormalEnemy(path);           // at (100, 0)
        Projectile p = new Projectile(0, 0, "projectile/arrow", target, 400, 15, 1.0, false);
        p.update(0.1);                                   // 40 px
        assertEquals(40, p.getX(), EPS);
        assertFalse(p.isFinished());
        assertEquals(NormalEnemy.HP, target.getHp());
    }

    @Test
    @DisplayName("On arrival it deals damage after armor and finishes")
    void hitsWithArmor() {
        Enemy tank = new TankEnemy(path);
        Projectile p = new Projectile(0, 0, "projectile/arrow", tank, 400, 15, 1.0, false);
        p.update(1.0);
        assertTrue(p.isFinished());
        assertEquals(TankEnemy.HP - (15 - TankEnemy.ARMOR), tank.getHp());
    }

    @Test
    @DisplayName("A piercing projectile ignores armor")
    void piercingIgnoresArmor() {
        Enemy tank = new TankEnemy(path);
        new Projectile(0, 0, "projectile/arrow", tank, 400, 15, 1.0, true).update(1.0);
        assertEquals(TankEnemy.HP - 15, tank.getHp());
    }

    @Test
    @DisplayName("If the target dies first, the projectile disappears without effect")
    void targetDiedFirst() {
        Enemy target = new NormalEnemy(path);
        Projectile p = new Projectile(0, 0, "projectile/arrow", target, 400, 15, 1.0, false);
        target.takeDamage(999);
        p.update(1.0);
        assertTrue(p.isFinished());
    }

    @Test
    @DisplayName("A projectile needs a target and a positive speed")
    void rejectsBadValues() {
        Enemy target = new NormalEnemy(path);
        assertThrows(IllegalArgumentException.class,
                () -> new Projectile(0, 0, "p", null, 400, 1, 1, false));
        assertThrows(IllegalArgumentException.class,
                () -> new Projectile(0, 0, "p", target, 0, 1, 1, false));
    }
}
