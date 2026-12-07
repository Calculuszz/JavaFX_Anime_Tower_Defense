package animetd.logic;

/**
 * The single damage formula of the game (FR-23).
 *
 * <p>Why one static method in its own class: every attack (sword, arrow, skill) must use
 * the same rule. If each unit computed damage itself, the rules could drift apart and a
 * balance change would need edits in many files. Here it is one line, easy to test and
 * easy to explain.</p>
 *
 * <p>Formula: {@code max(1, round(damage * buffMultiplier) - armor)}. The minimum of
 * {@code 1} means a hit always does something, even against heavy armor.</p>
 */
public final class DamageCalculator {

    /** The smallest damage a hit can do. */
    public static final int MIN_DAMAGE = 1;

    private DamageCalculator() {
        // Only holds a static method.
    }

    /**
     * Calculates the damage one hit deals.
     *
     * <p>Example: damage 30, no buff (1.0), armor 10 gives {@code max(1, 30 - 10) = 20}.
     * Magic attacks pass {@code armor = 0} because magic ignores armor.</p>
     *
     * @param damage         the attacker's damage, {@code 0} or greater
     * @param buffMultiplier damage multiplier from buffs, {@code 1.0} means no buff
     * @param armor          the target's armor, {@code 0} or greater
     * @return damage to apply, at least {@link #MIN_DAMAGE}
     * @throws IllegalArgumentException if any value is negative
     */
    public static int calculate(int damage, double buffMultiplier, int armor) {
        if (damage < 0 || buffMultiplier < 0 || armor < 0) {
            throw new IllegalArgumentException("damage, buff and armor must not be negative");
        }
        int buffed = (int) Math.round(damage * buffMultiplier);
        return Math.max(MIN_DAMAGE, buffed - armor);
    }
}
