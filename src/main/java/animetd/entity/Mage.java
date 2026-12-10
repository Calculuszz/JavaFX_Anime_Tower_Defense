package animetd.entity;

import animetd.entity.effect.BurnEffect;
import animetd.logic.GameState;

import java.util.List;

/**
 * A magic unit: hits every enemy in range at once, ignores armor, and sets them on fire.
 *
 * <p>Attack: magic damage to all enemies in range plus a short {@link BurnEffect}.
 * Skill "Inferno": a strong, long burn on every enemy in range.</p>
 */
public class Mage extends Unit {

    /** How many of this line can stand on the map at the same time. */
    public static final int MAX_COUNT = 3;
    /** Price. */
    public static final int COST = 180;
    /** Magic damage per hit. */
    public static final int DAMAGE = 20;
    /** Attack range in pixels. */
    public static final double RANGE = 160;
    /** Seconds between attacks. */
    public static final double COOLDOWN = 1.5;
    /** Seconds between skills. */
    public static final double SKILL_COOLDOWN = 12;
    /** Burn from a normal attack: damage per second. */
    public static final double BURN_DPS = 5;
    /** Burn from a normal attack: seconds. */
    public static final double BURN_DURATION = 3;
    /** Burn from Inferno: damage per second. */
    public static final double SKILL_BURN_DPS = 20;
    /** Burn from Inferno: seconds. */
    public static final double SKILL_BURN_DURATION = 5;

    /**
     * Creates a mage at the given position.
     *
     * @param x x of the centre in map pixels
     * @param y y of the centre in map pixels
     */
    public Mage(double x, double y) {
        this(x, y, UnitType.MAGE);
    }

    /**
     * Creates a unit of one of this line's {@link UnitType}s.
     *
     * @param x    x of the centre in map pixels
     * @param y    y of the centre in map pixels
     * @param type the type, which must belong to the {@link UnitLine#MAGE} line
     * @throws IllegalArgumentException if {@code type} is null or from another line
     */
    public Mage(double x, double y, UnitType type) {
        super(x, y, UnitType.checkLine(type, UnitLine.MAGE), RANGE, COOLDOWN,
                SKILL_COOLDOWN, true);
    }

    @Override
    protected void performAttack(List<Enemy> inRange) {
        for (Enemy e : inRange) {
            dealDamage(e, 1.0, true);
            e.applyEffect(new BurnEffect(BURN_DPS * power(), BURN_DURATION));
        }
    }

    @Override
    protected void performSkill(List<Enemy> inRange, GameState state) {
        for (Enemy e : inRange) {
            e.applyEffect(new BurnEffect(SKILL_BURN_DPS * power(), SKILL_BURN_DURATION));
        }
    }
}
