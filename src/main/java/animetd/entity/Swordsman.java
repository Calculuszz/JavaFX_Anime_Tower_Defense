package animetd.entity;

import animetd.logic.GameState;

import java.util.List;

/**
 * A melee unit: short range, strong single hits, cannot reach flying enemies.
 *
 * <p>Attack: hits one target chosen by the target mode.
 * Skill "Wide Slash": hits every enemy in range for double damage.</p>
 */
public class Swordsman extends Unit {

    /** How many of this line can stand on the map at the same time. */
    public static final int MAX_COUNT = 5;
    /** Price. */
    public static final int COST = 100;
    /** Damage per hit. */
    public static final int DAMAGE = 30;
    /** Attack range in pixels. */
    public static final double RANGE = 80;
    /** Seconds between attacks. */
    public static final double COOLDOWN = 0.8;
    /** Seconds between skills. */
    public static final double SKILL_COOLDOWN = 10;
    /** Damage multiplier of Wide Slash. */
    public static final double SKILL_MULTIPLIER = 2.0;

    /**
     * Creates a swordsman at the given position.
     *
     * @param x x of the centre in map pixels
     * @param y y of the centre in map pixels
     */
    public Swordsman(double x, double y) {
        this(x, y, UnitType.SWORDSMAN);
    }

    /**
     * Creates a unit of one of this line's {@link UnitType}s.
     *
     * @param x    x of the centre in map pixels
     * @param y    y of the centre in map pixels
     * @param type the type, which must belong to the {@link UnitLine#SWORDSMAN} line
     * @throws IllegalArgumentException if {@code type} is null or from another line
     */
    public Swordsman(double x, double y, UnitType type) {
        super(x, y, UnitType.checkLine(type, UnitLine.SWORDSMAN), RANGE, COOLDOWN,
                SKILL_COOLDOWN, false);
    }

    @Override
    protected void performAttack(List<Enemy> inRange) {
        dealDamage(findTarget(inRange), 1.0, false);
    }

    @Override
    protected void performSkill(List<Enemy> inRange, GameState state) {
        for (Enemy e : inRange) {
            dealDamage(e, SKILL_MULTIPLIER, false);
        }
    }
}
