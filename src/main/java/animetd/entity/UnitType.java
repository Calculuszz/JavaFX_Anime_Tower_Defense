package animetd.entity;

/**
 * The kinds of unit a player can buy.
 *
 * <p>Why an enum: the GUI sends {@code UnitType.ARCHER} instead of a text such as
 * {@code "archer"}, so a typo is a compile error, not a bug at run time. This enum is
 * also the one place that knows which class to {@code new} for each kind (a simple
 * factory), so {@code GameState} never has to.</p>
 */
public enum UnitType {
    /** Melee, one target, cannot hit flying enemies. */
    SWORDSMAN,
    /** Ranged, shoots arrows, can hit flying enemies. */
    ARCHER,
    /** Area magic that ignores armor and burns. */
    MAGE,
    /** Slows enemies and gives money. */
    SUPPORT;

    /**
     * Returns the price of a new level 1 unit of this kind.
     *
     * @return the price, the same value as the unit class's {@code COST}
     */
    public int getCost() {
        // A switch on an enum is checked by the compiler: forgetting a case is an error.
        return switch (this) {
            case SWORDSMAN -> Swordsman.COST;
            case ARCHER -> Archer.COST;
            case MAGE -> Mage.COST;
            case SUPPORT -> Support.COST;
        };
    }

    /**
     * Creates a new level 1 unit of this kind.
     *
     * @param x x of the centre in map pixels
     * @param y y of the centre in map pixels
     * @return a new unit, never {@code null}
     */
    public Unit create(double x, double y) {
        return switch (this) {
            case SWORDSMAN -> new Swordsman(x, y);
            case ARCHER -> new Archer(x, y);
            case MAGE -> new Mage(x, y);
            case SUPPORT -> new Support(x, y);
        };
    }
}
