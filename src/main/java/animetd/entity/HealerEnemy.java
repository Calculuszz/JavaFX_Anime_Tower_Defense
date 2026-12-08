package animetd.entity;

import animetd.logic.GameState;
import animetd.logic.Path;

import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * An enemy that periodically heals nearby allies within {@value #RANGE} pixels by
 * {@code 10%} of each target's max HP, at a random interval between
 * {@value #MIN_COOLDOWN} and {@value #MAX_COOLDOWN} seconds.
 *
 * <p>Example: when it heals, a Tank (max 250 HP) within 100 px gains +25 HP, a Normal
 * (60 HP) gains +6 HP, a Fast (40 HP) gains +4 HP, the boss gains nothing (cannot be
 * healed), and the healer never heals itself.</p>
 */
public class HealerEnemy extends Enemy implements SkillUser {

    /** Starting HP. */
    public static final int HP = 70;
    /** Speed in pixels per second. */
    public static final double SPEED = 60;
    /** Flat reduction on physical damage. */
    public static final int ARMOR = 0;
    /** Money for a kill. */
    public static final int REWARD = 20;
    /** HP the base loses when it gets through. */
    public static final int BASE_DAMAGE = 1;
    /** Heal radius in pixels. */
    public static final double RANGE = 128.0;
    /** Fraction of the target's max HP restored per heal. */
    public static final double HEAL_PERCENT = 0.10;
    /** Minimum seconds between two heals. */
    public static final double MIN_COOLDOWN = 2.0;
    /** Maximum seconds between two heals. */
    public static final double MAX_COOLDOWN = 9.0;

    private final RandomGenerator random;
    private double cooldown;
    private double timer;

    /**
     * Creates a healer enemy at the start of the path using a default random generator.
     *
     * @param path the road to walk along
     */
    public HealerEnemy(Path path) {
        this(path, new Random());
    }

    /**
     * Package-private constructor for tests that need a deterministic cooldown roll.
     *
     * @param path   the road to walk along
     * @param random source of random numbers in {@code [0.0, 1.0)}
     * @throws IllegalArgumentException if {@code random} is null
     */
    HealerEnemy(Path path, RandomGenerator random) {
        super(path, "enemy/healer", HP, SPEED, ARMOR, REWARD, BASE_DAMAGE);
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.random = random;
        rollCooldown();
    }

    private void rollCooldown() {
        cooldown = MIN_COOLDOWN + random.nextDouble() * (MAX_COOLDOWN - MIN_COOLDOWN);
        timer = cooldown;
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        if (deltaSeconds > 0 && !isDead()) {
            timer = Math.max(0, timer - deltaSeconds);
        }
    }

    /**
     * Heals every living, healable ally (excluding itself) within {@value #RANGE} pixels
     * by {@code max(1, round(targetMaxHp * 0.10))}, then rolls the next cooldown.
     *
     * @param state the running stage
     * @throws IllegalStateException    if the skill is still on cooldown
     * @throws IllegalArgumentException if {@code state} is null
     */
    @Override
    public void useSkill(GameState state) {
        if (state == null) {
            throw new IllegalArgumentException("state must not be null");
        }
        if (!isSkillReady()) {
            throw new IllegalStateException("healer skill is on cooldown");
        }
        for (Enemy other : state.getEnemies()) {
            if (other == this || other.isDead() || !other.canBeHealed()) {
                continue;
            }
            if (distanceTo(other) <= RANGE) {
                int healAmount = Math.max(1, (int) Math.round(other.getMaxHp() * HEAL_PERCENT));
                other.heal(healAmount);
            }
        }
        rollCooldown();
    }

    @Override
    public double getSkillCooldown() {
        return cooldown;
    }

    @Override
    public boolean isSkillReady() {
        return timer <= 0;
    }
}
