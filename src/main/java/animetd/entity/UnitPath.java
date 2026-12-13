package animetd.entity;

/**
 * The path a unit picks once it reaches {@value Unit#MAX_LEVEL} stars. A path is free and
 * can be picked only once; it multiplies one stat for good.
 *
 * <pre>
 *            damage   range   attack cooldown
 * POWER       x1.5      -          -          hits harder (bosses, tanks)
 * SPEED        -        -        x0.6         hits more often (fast enemies, swarms)
 * RANGE        -       x1.3        -          reaches more of the road
 * </pre>
 *
 * <p>Why each constant stores its multipliers (constructor fields) instead of an
 * {@code if (path == POWER)} in {@link Unit}: the numbers sit next to the name, {@link Unit}
 * just multiplies by all three, and a new path is one new line here with no other change.
 * A multiplier of {@code 1.0} means "this path does not touch that stat".</p>
 */
public enum UnitPath {
    /** Damage x1.5. */
    POWER("Power", 1.5, 1.0, 1.0),
    /** Attack cooldown x0.6, so about 1.67 times as many attacks. */
    SPEED("Speed", 1.0, 1.0, 0.6),
    /** Range x1.3. */
    RANGE("Range", 1.0, 1.3, 1.0);

    private final String displayName;
    private final double damageMultiplier;
    private final double rangeMultiplier;
    private final double cooldownMultiplier;

    UnitPath(String displayName, double damageMultiplier, double rangeMultiplier,
             double cooldownMultiplier) {
        this.displayName = displayName;
        this.damageMultiplier = damageMultiplier;
        this.rangeMultiplier = rangeMultiplier;
        this.cooldownMultiplier = cooldownMultiplier;
    }

    /**
     * Returns the display name of this path.
     *
     * @return the name shown on the GUI button, for example "Power"
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the damage multiplier applied by this path.
     *
     * @return what damage is multiplied by, {@code 1.0} if this path leaves it alone
     */
    public double getDamageMultiplier() {
        return damageMultiplier;
    }

    /**
     * Returns the range multiplier applied by this path.
     *
     * @return what range is multiplied by, {@code 1.0} if this path leaves it alone
     */
    public double getRangeMultiplier() {
        return rangeMultiplier;
    }

    /**
     * Returns the attack cooldown multiplier applied by this path.
     *
     * @return what the attack cooldown is multiplied by, below {@code 1.0} = faster
     */
    public double getCooldownMultiplier() {
        return cooldownMultiplier;
    }
}
