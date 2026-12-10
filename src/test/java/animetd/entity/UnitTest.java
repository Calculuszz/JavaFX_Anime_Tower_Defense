package animetd.entity;

import animetd.entity.effect.BurnEffect;
import animetd.logic.GameState;
import animetd.logic.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the shared unit rules (cooldown, targeting, upgrade, sell) and what makes each of
 * the four units different.
 */
class UnitTest {

    private static final double EPS = 1e-9;
    /** A straight road along y = 0, so an enemy's x equals its distance travelled. */
    private final Path path = new Path(new double[][] {{0, 0}, {2000, 0}});

    /** Creates an enemy and puts it at the given distance along the path. */
    private <E extends Enemy> E at(E enemy, double distance) {
        enemy.setDistanceTravelled(distance);
        return enemy;
    }

    @Nested
    @DisplayName("Shared rules")
    class Shared {

        @Test
        @DisplayName("After attacking, a unit waits for its cooldown")
        void cooldown() {
            Unit sword = new Swordsman(100, 0);
            List<Enemy> enemies = List.of(at(new NormalEnemy(path), 100));
            assertTrue(sword.canAttack());
            sword.attack(enemies);
            assertFalse(sword.canAttack());
            sword.update(Swordsman.COOLDOWN / 2);
            assertFalse(sword.canAttack());
            sword.update(Swordsman.COOLDOWN / 2);
            assertTrue(sword.canAttack());
        }

        @Test
        @DisplayName("With nothing in range, the cooldown is not used")
        void noTargetKeepsCooldown() {
            Unit sword = new Swordsman(100, 0);
            sword.attack(List.of(at(new NormalEnemy(path), 500)));
            assertTrue(sword.canAttack());
        }

        @Test
        @DisplayName("Target modes pick the first, strongest or closest enemy")
        void targetModes() {
            Unit sword = new Swordsman(100, 0);
            Enemy near = at(new NormalEnemy(path), 100);   // closest, 60 HP
            Enemy front = at(new NormalEnemy(path), 170);  // furthest along
            Enemy tank = at(new TankEnemy(path), 40);      // most HP
            List<Enemy> all = List.of(near, front, tank);

            assertEquals(front, sword.findTarget(all));
            sword.setTargetMode(TargetMode.STRONGEST);
            assertEquals(tank, sword.findTarget(all));
            sword.setTargetMode(TargetMode.CLOSEST);
            assertEquals(near, sword.findTarget(all));
        }

        @Test
        @DisplayName("Upgrading raises level, damage x1.3, range x1.1 and cost x1.5 up to 5 stars, then throws")
        void upgradeToMax() {
            Unit sword = new Swordsman(0, 0);                    // damage 30, price 100
            int[] costs = {100, 150, 225, 338};                  // 337.5 rounds to 338
            int[] damage = {39, 51, 66, 86};                     // x1.3 each time, rounded
            for (int i = 0; i < costs.length; i++) {
                assertEquals(costs[i], sword.getUpgradeCost());
                sword.upgrade();
                assertEquals(i + 2, sword.getLevel());
                assertEquals(damage[i], sword.getDamage());
            }
            assertEquals(5, Unit.MAX_LEVEL);
            assertEquals(Unit.MAX_LEVEL, sword.getLevel());
            assertEquals(Swordsman.RANGE * Math.pow(1.1, 4), sword.getRange(), EPS);
            assertFalse(sword.canUpgrade());
            assertThrows(IllegalStateException.class, sword::upgrade);
        }

        private Unit maxed(Unit unit) {
            while (unit.canUpgrade()) {
                unit.upgrade();
            }
            return unit;
        }

        @Test
        @DisplayName("A path can be picked only at max stars, only once")
        void pathOnlyAtMaxOnce() {
            Unit sword = new Swordsman(0, 0);
            assertFalse(sword.canChoosePath());
            assertThrows(IllegalStateException.class, () -> sword.choosePath(UnitPath.POWER));
            maxed(sword);
            assertTrue(sword.canChoosePath());
            assertThrows(IllegalArgumentException.class, () -> sword.choosePath(null));
            sword.choosePath(UnitPath.SPEED);
            assertEquals(UnitPath.SPEED, sword.getPath());
            assertFalse(sword.canChoosePath());
            assertThrows(IllegalStateException.class, () -> sword.choosePath(UnitPath.POWER));
        }

        @Test
        @DisplayName("POWER multiplies damage, SPEED cooldown, RANGE range; the others stay")
        void pathMultipliers() {
            Unit power = maxed(new Swordsman(0, 0));
            Unit speed = maxed(new Swordsman(0, 0));
            Unit range = maxed(new Swordsman(0, 0));
            int dmg = power.getDamage();                         // 86
            double rng = power.getRange();

            power.choosePath(UnitPath.POWER);
            assertEquals(129, power.getDamage());                // 86 * 1.5
            assertEquals(rng, power.getRange(), EPS);
            assertEquals(Swordsman.COOLDOWN, power.getCooldown(), EPS);

            speed.choosePath(UnitPath.SPEED);
            assertEquals(dmg, speed.getDamage());
            assertEquals(Swordsman.COOLDOWN * 0.6, speed.getCooldown(), EPS);

            range.choosePath(UnitPath.RANGE);
            assertEquals(dmg, range.getDamage());
            assertEquals(rng * 1.3, range.getRange(), EPS);
        }

        @Test
        @DisplayName("SPEED path really attacks sooner: the new cooldown is used after a hit")
        void speedPathAttacksSooner() {
            Unit sword = maxed(new Swordsman(100, 0));
            sword.choosePath(UnitPath.SPEED);
            sword.attack(List.of(at(new TankEnemy(path), 100)));
            assertFalse(sword.canAttack());
            sword.update(Swordsman.COOLDOWN * 0.6);
            assertTrue(sword.canAttack());
        }

        @Test
        @DisplayName("Selling returns 50% of everything spent")
        void sellValue() {
            Unit sword = new Swordsman(0, 0);
            assertEquals(Swordsman.COST / 2, sword.getSellValue());
            sword.upgrade();                                     // spent 100 + 100
            assertEquals(100, sword.getSellValue());
        }

        @Test
        @DisplayName("Skills start on cooldown and throw if used too early")
        void skillCooldown() {
            Unit sword = new Swordsman(0, 0);
            assertFalse(sword.isSkillReady());
            assertThrows(IllegalStateException.class, () -> sword.useSkill(new GameState()));
            sword.update(Swordsman.SKILL_COOLDOWN);
            assertTrue(sword.isSkillReady());
        }
    }

    @Nested
    @DisplayName("Swordsman")
    class SwordsmanTests {

        @Test
        @DisplayName("Hits exactly one enemy (the first one) for 30")
        void singleTarget() {
            Unit sword = new Swordsman(100, 0);
            Enemy back = at(new NormalEnemy(path), 50);
            Enemy front = at(new NormalEnemy(path), 150);
            sword.attack(List.of(back, front));
            assertEquals(NormalEnemy.HP - Swordsman.DAMAGE, front.getHp());
            assertEquals(NormalEnemy.HP, back.getHp());
        }

        @Test
        @DisplayName("Cannot hit flying enemies")
        void cannotHitFlying() {
            Unit sword = new Swordsman(100, 0);
            Enemy bat = at(new FlyingEnemy(path), 100);
            sword.attack(List.of(bat));
            assertEquals(FlyingEnemy.HP, bat.getHp());
            assertFalse(sword.canHitFlying());
        }

        @Test
        @DisplayName("Wide Slash hits every enemy in range for double damage")
        void wideSlash() {
            Unit sword = new Swordsman(100, 0);
            GameState state = new GameState();
            state.spawnEnemy(at(new TankEnemy(path), 60));
            state.spawnEnemy(at(new TankEnemy(path), 140));
            sword.update(Swordsman.SKILL_COOLDOWN);
            sword.useSkill(state);
            for (Enemy e : state.getEnemies()) {
                assertEquals(TankEnemy.HP - (60 - TankEnemy.ARMOR), e.getHp());
            }
        }
    }

    @Nested
    @DisplayName("Archer")
    class ArcherTests {

        @Test
        @DisplayName("Attacking creates a projectile instead of instant damage")
        void createsProjectile() {
            Unit archer = new Archer(0, 0);
            Enemy target = at(new NormalEnemy(path), 100);
            archer.attack(List.of(target));
            assertEquals(NormalEnemy.HP, target.getHp());

            List<Projectile> shots = archer.drainProjectiles();
            assertEquals(1, shots.size());
            assertTrue(archer.drainProjectiles().isEmpty());

            shots.get(0).update(1.0);
            assertEquals(NormalEnemy.HP - Archer.DAMAGE, target.getHp());
        }

        @Test
        @DisplayName("Can hit flying enemies")
        void hitsFlying() {
            Unit archer = new Archer(0, 0);
            archer.attack(List.of(at(new FlyingEnemy(path), 100)));
            assertEquals(1, archer.drainProjectiles().size());
        }

        @Test
        @DisplayName("Piercing Shot fires a triple-damage arrow that ignores armor")
        void piercingShot() {
            Unit archer = new Archer(0, 0);
            GameState state = new GameState();
            Enemy tank = at(new TankEnemy(path), 100);
            state.spawnEnemy(tank);
            archer.update(Archer.SKILL_COOLDOWN);
            archer.useSkill(state);
            Projectile arrow = archer.drainProjectiles().get(0);
            assertTrue(arrow.ignoresArmor());
            arrow.update(1.0);
            assertEquals(TankEnemy.HP - Archer.DAMAGE * 3, tank.getHp());
        }
    }

    @Nested
    @DisplayName("Mage")
    class MageTests {

        @Test
        @DisplayName("Hits every enemy in range with magic (ignores armor) and burns them")
        void hitsManyAndBurns() {
            Unit mage = new Mage(100, 0);
            Enemy a = at(new NormalEnemy(path), 50);
            Enemy b = at(new NormalEnemy(path), 150);
            Enemy tank = at(new TankEnemy(path), 200);
            Enemy far = at(new NormalEnemy(path), 400);
            mage.attack(List.of(a, b, tank, far));

            assertEquals(NormalEnemy.HP - Mage.DAMAGE, a.getHp());
            assertEquals(NormalEnemy.HP - Mage.DAMAGE, b.getHp());
            assertEquals(TankEnemy.HP - Mage.DAMAGE, tank.getHp());
            assertEquals(NormalEnemy.HP, far.getHp());
            assertInstanceOf(BurnEffect.class, a.getEffects().get(0));
            assertTrue(far.getEffects().isEmpty());
        }

        @Test
        @DisplayName("Inferno puts a strong burn on every enemy in range")
        void inferno() {
            Unit mage = new Mage(100, 0);
            GameState state = new GameState();
            state.spawnEnemy(at(new NormalEnemy(path), 100));
            mage.update(Mage.SKILL_COOLDOWN);
            mage.useSkill(state);
            BurnEffect burn = (BurnEffect) state.getEnemies().get(0).getEffects().get(0);
            assertEquals(Mage.SKILL_BURN_DPS, burn.getDamagePerSecond(), EPS);
        }
    }

    @Nested
    @DisplayName("Support")
    class SupportTests {

        @Test
        @DisplayName("Slows enemies in range without hurting them")
        void slows() {
            Unit support = new Support(100, 0);
            Enemy e = at(new NormalEnemy(path), 100);
            support.attack(List.of(e));
            assertEquals(NormalEnemy.HP, e.getHp());
            assertEquals(NormalEnemy.SPEED * (1 - Support.SLOW_PERCENT), e.getEffectiveSpeed(), EPS);
        }

        @Test
        @DisplayName("Golden Blessing gives the player money")
        void goldenBlessing() {
            Unit support = new Support(0, 0);
            GameState state = new GameState();
            support.update(Support.SKILL_COOLDOWN);
            support.useSkill(state);
            assertEquals(Support.SKILL_MONEY, state.getMoney());
        }
    }

    @Test
    @DisplayName("Every unit can be used through the Attacker, Upgradable and SkillUser interfaces")
    void polymorphism() {
        List<Unit> units = List.of(new Swordsman(0, 0), new Archer(0, 0),
                new Mage(0, 0), new Support(0, 0));
        for (Unit u : units) {
            assertInstanceOf(Attacker.class, u);
            assertInstanceOf(Upgradable.class, u);
            assertInstanceOf(SkillUser.class, u);
        }
    }
}
