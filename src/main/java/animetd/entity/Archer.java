package animetd.entity;

import animetd.logic.GameState;

import java.util.List;

/**
 * A ranged unit that shoots arrows ({@link Projectile}). Long range, can hit flyers.
 *
 * <p>Attack: fires one arrow at the chosen target. The damage happens when the arrow
 * arrives, not immediately.
 * Skill "Piercing Shot": a triple-damage arrow that ignores armor.</p>
 */
public class Archer extends Unit {

    /** How many of this line can stand on the map at the same time. */
    public static final int MAX_COUNT = 5;
    /** Price. */
    public static final int COST = 120;
    /** Damage per arrow. */
    public static final int DAMAGE = 15;
    /** Attack range in pixels. */
    public static final double RANGE = 220;
    /** Seconds between attacks. */
    public static final double COOLDOWN = 0.6;
    /** Seconds between skills. */
    public static final double SKILL_COOLDOWN = 8;
    /** Damage multiplier of Piercing Shot. */
    public static final double SKILL_MULTIPLIER = 3.0;
    /** Arrow speed in pixels per second. */
    public static final double ARROW_SPEED = 400;

    /**
     * Creates an archer at the given position.
     *
     * @param x x of the centre in map pixels
     * @param y y of the centre in map pixels
     */
    public Archer(double x, double y) {
        this(x, y, UnitType.ARCHER);
    }

    /**
     * Creates a unit of one of this line's {@link UnitType}s.
     *
     * @param x    x of the centre in map pixels
     * @param y    y of the centre in map pixels
     * @param type the type, which must belong to the {@link UnitLine#ARCHER} line
     * @throws IllegalArgumentException if {@code type} is null or from another line
     */
    public Archer(double x, double y, UnitType type) {
        super(x, y, UnitType.checkLine(type, UnitLine.ARCHER), RANGE, COOLDOWN,
                SKILL_COOLDOWN, true);
    }

    @Override
    protected void performAttack(List<Enemy> inRange) {
        fireProjectile(arrow(findTarget(inRange), getBuffMultiplier(), false));
    }

    @Override
    protected void performSkill(List<Enemy> inRange, GameState state) {
        if (!inRange.isEmpty()) {
            fireProjectile(arrow(findTarget(inRange), getBuffMultiplier() * SKILL_MULTIPLIER, true));
        }
    }

    private Projectile arrow(Enemy target, double multiplier, boolean piercing) {
        return new Projectile(getX(), getY(), "projectile/arrow", target, ARROW_SPEED,
                getDamage(), multiplier, piercing);
    }
}
