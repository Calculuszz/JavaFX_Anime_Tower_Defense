package animetd.entity;

/**
 * The four lines (classes) of units. Each line has one Java class that holds its
 * behaviour, and four {@link UnitType}s, one per {@link Rarity}.
 *
 * <pre>
 * line       COMMON      RARE       LEGENDARY  MYTHIC
 * SWORDSMAN  Swordsman   Knight     Paladin    Sword Saint
 * ARCHER     Archer      Ranger     Hawkeye    Star Archer
 * MAGE       Mage        Sorcerer   Archmage   Void Sage
 * SUPPORT    Support     Cleric     Oracle     Goddess
 * </pre>
 *
 * <p>Why a line and a rarity instead of 16 classes: the four rarities of a line behave
 * the same way and only differ in numbers. Inheritance is used where behaviour differs
 * (the 4 lines), plain data where only numbers differ (the rarity).</p>
 */
public enum UnitLine {
    /** Melee, one target, cannot hit flying enemies. */
    SWORDSMAN,
    /** Ranged arrows, can hit flying enemies. */
    ARCHER,
    /** Area magic that ignores armor and burns. */
    MAGE,
    /** Slows enemies and gives money. */
    SUPPORT;

    /**
     * Returns the price of the Common unit of this line.
     *
     * @return the line's base cost
     */
    public int getBaseCost() {
        return switch (this) {
            case SWORDSMAN -> Swordsman.COST;
            case ARCHER -> Archer.COST;
            case MAGE -> Mage.COST;
            case SUPPORT -> Support.COST;
        };
    }

    /**
     * Returns the damage per hit of the Common unit of this line.
     *
     * @return the line's base damage
     */
    public int getBaseDamage() {
        return switch (this) {
            case SWORDSMAN -> Swordsman.DAMAGE;
            case ARCHER -> Archer.DAMAGE;
            case MAGE -> Mage.DAMAGE;
            case SUPPORT -> Support.DAMAGE;
        };
    }

    /**
     * How many units of this line can stand on the map at the same time, for example
     * Mage = 3. Read from the unit classes, the same way as {@link #getBaseCost()}.
     *
     * @return the placement limit of this line
     */
    public int getMaxCount() {
        return switch (this) {
            case SWORDSMAN -> Swordsman.MAX_COUNT;
            case ARCHER -> Archer.MAX_COUNT;
            case MAGE -> Mage.MAX_COUNT;
            case SUPPORT -> Support.MAX_COUNT;
        };
    }
}
