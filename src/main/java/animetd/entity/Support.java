package animetd.entity;

import animetd.entity.effect.SlowEffect;
import animetd.logic.GameState;

import java.util.List;

/**
 * A support unit that does no damage. It slows enemies so other units get more hits.
 *
 * <p>Attack: applies a {@link SlowEffect} to every enemy in range.
 * Skill "Golden Blessing": gives the player bonus money.</p>
 *
 * <p>This class shows that "attack" can mean something other than damage: the method
 * name is the same, the behaviour is completely different (polymorphism).</p>
 */
public class Support extends Unit {

    /** How many of this line can stand on the map at the same time. */
    public static final int MAX_COUNT = 2;
    /** Price. */
    public static final int COST = 150;
    /** Support units deal no damage. */
    public static final int DAMAGE = 0;
    /** Range in pixels. */
    public static final double RANGE = 140;
    /** Seconds between slows. */
    public static final double COOLDOWN = 1.0;
    /** Seconds between skills. */
    public static final double SKILL_COOLDOWN = 15;
    /** How much the slow reduces speed (40%). */
    public static final double SLOW_PERCENT = 0.4;
    /** Seconds the slow lasts. */
    public static final double SLOW_DURATION = 2;
    /** Money given by Golden Blessing. */
    public static final int SKILL_MONEY = 50;

    /**
     * Creates a support unit at the given position.
     *
     * @param x x of the centre in map pixels
     * @param y y of the centre in map pixels
     */
    public Support(double x, double y) {
        this(x, y, UnitType.SUPPORT);
    }

    /**
     * Creates a unit of one of this line's {@link UnitType}s.
     *
     * @param x    x of the centre in map pixels
     * @param y    y of the centre in map pixels
     * @param type the type, which must belong to the {@link UnitLine#SUPPORT} line
     * @throws IllegalArgumentException if {@code type} is null or from another line
     */
    public Support(double x, double y, UnitType type) {
        super(x, y, UnitType.checkLine(type, UnitLine.SUPPORT), RANGE, COOLDOWN,
                SKILL_COOLDOWN, true);
    }

    @Override
    protected void performAttack(List<Enemy> inRange) {
        for (Enemy e : inRange) {
            // Support has no damage, so its rarity makes the slow last longer instead.
            e.applyEffect(new SlowEffect(SLOW_PERCENT, SLOW_DURATION * power()));
        }
    }

    @Override
    protected void performSkill(List<Enemy> inRange, GameState state) {
        state.addMoney(getSkillMoney());
    }

    /**
     * Returns the money Golden Blessing gives: {@value #SKILL_MONEY} times the rarity's
     * attack multiplier, for example 50 for Support and 110 for Goddess.
     *
     * @return money per skill use
     */
    public int getSkillMoney() {
        return (int) Math.round(SKILL_MONEY * power());
    }

    /**
     * Golden Blessing gives money, so it does not need an enemy in range. It is still only
     * used while enemies are on the map, so the bonus comes during waves.
     *
     * @return {@code false}
     */
    @Override
    protected boolean skillNeedsTargetInRange() {
        return false;
    }
}
