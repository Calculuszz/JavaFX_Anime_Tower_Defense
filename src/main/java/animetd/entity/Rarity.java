package animetd.entity;

/**
 * How rare a unit is in the gacha. Rarer units hit harder and cost a little more.
 *
 * <pre>
 *             chance  attack  cost
 * COMMON        75%    x1.0   x1.0
 * RARE          20%    x1.3   x1.1
 * LEGENDARY      4%    x1.7   x1.25
 * MYTHIC         1%    x2.2   x1.4
 * </pre>
 *
 * <p>Why an enum with fields: each rarity carries its own numbers, so the rule "rarer =
 * stronger" lives in one place. Adding a rarity means adding one line here, not editing
 * every unit class.</p>
 */
public enum Rarity {
    /** Easy to get. */
    COMMON(1.0, 1.0),
    /** Less common. */
    RARE(1.3, 1.1),
    /** Hard to get. */
    LEGENDARY(1.7, 1.25),
    /** The rarest. */
    MYTHIC(2.2, 1.4);

    private final double attackMultiplier;
    private final double costMultiplier;

    Rarity(double attackMultiplier, double costMultiplier) {
        this.attackMultiplier = attackMultiplier;
        this.costMultiplier = costMultiplier;
    }

    /**
     * Returns how much stronger this rarity is than Common: damage, burn and support
     * effects are multiplied by it.
     *
     * @return 1.0, 1.3, 1.7 or 2.2
     */
    public double getAttackMultiplier() {
        return attackMultiplier;
    }

    /**
     * Returns how much more this rarity costs to place than Common.
     *
     * @return 1.0, 1.1, 1.25 or 1.4
     */
    public double getCostMultiplier() {
        return costMultiplier;
    }
}
