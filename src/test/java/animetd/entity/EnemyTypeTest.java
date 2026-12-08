package animetd.entity;

import animetd.logic.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Tests that every enemy type creates the right class at the start of the road.
 */
class EnemyTypeTest {

    private final Path path = new Path(new double[][] {{10, 20}, {500, 20}});

    @Test
    @DisplayName("Each type creates its own class, standing at the first waypoint")
    void createsRightClass() {
        assertInstanceOf(NormalEnemy.class, EnemyType.NORMAL.create(path));
        assertInstanceOf(FastEnemy.class, EnemyType.FAST.create(path));
        assertInstanceOf(TankEnemy.class, EnemyType.TANK.create(path));
        assertInstanceOf(FlyingEnemy.class, EnemyType.FLYING.create(path));
        assertInstanceOf(BossEnemy.class, EnemyType.BOSS.create(path));
        assertInstanceOf(ShieldEnemy.class, EnemyType.SHIELD.create(path));
        assertInstanceOf(HealerEnemy.class, EnemyType.HEALER.create(path));
        assertInstanceOf(SplitterEnemy.class, EnemyType.SPLITTER.create(path));
        for (EnemyType type : EnemyType.values()) {
            Enemy e = type.create(path);
            assertEquals(10, e.getX(), type.name());
            assertEquals(20, e.getY(), type.name());
        }
    }
}
