package animetd.entity;

/**
 * Every kind of unit a player can own and place: 4 lines x 4 rarities = 16 types.
 *
 * <p>Why an enum: the GUI sends {@code UnitType.ARCHER} instead of a text such as
 * {@code "archer"}, so a typo is a compile error, not a bug at run time. This enum is
 * also the one place that knows which class to {@code new} for each kind (a simple
 * factory), so {@code GameState} never has to.</p>
 *
 * <p>The first four constants are the Common units and keep their old names, so code
 * written before the gacha (and the GUI) still compiles. Each constant is built from a
 * {@link UnitLine} and a {@link Rarity}; the numbers come from those two:</p>
 * <pre>
 * Knight = SWORDSMAN line, RARE:  cost round(100 x 1.1) = 110, damage round(30 x 1.3) = 39
 * </pre>
 */
public enum UnitType {
    /** Common swordsman. */
    SWORDSMAN(UnitLine.SWORDSMAN, Rarity.COMMON, "Swordsman"),
    /** Common archer. */
    ARCHER(UnitLine.ARCHER, Rarity.COMMON, "Archer"),
    /** Common mage. */
    MAGE(UnitLine.MAGE, Rarity.COMMON, "Mage"),
    /** Common support. */
    SUPPORT(UnitLine.SUPPORT, Rarity.COMMON, "Support"),

    /** Rare swordsman. */
    KNIGHT(UnitLine.SWORDSMAN, Rarity.RARE, "Knight"),
    /** Rare archer. */
    RANGER(UnitLine.ARCHER, Rarity.RARE, "Ranger"),
    /** Rare mage. */
    SORCERER(UnitLine.MAGE, Rarity.RARE, "Sorcerer"),
    /** Rare support. */
    CLERIC(UnitLine.SUPPORT, Rarity.RARE, "Cleric"),

    /** Legendary swordsman. */
    PALADIN(UnitLine.SWORDSMAN, Rarity.LEGENDARY, "Paladin"),
    /** Legendary archer. */
    HAWKEYE(UnitLine.ARCHER, Rarity.LEGENDARY, "Hawkeye"),
    /** Legendary mage. */
    ARCHMAGE(UnitLine.MAGE, Rarity.LEGENDARY, "Archmage"),
    /** Legendary support. */
    ORACLE(UnitLine.SUPPORT, Rarity.LEGENDARY, "Oracle"),

    /** Mythic swordsman. */
    SWORD_SAINT(UnitLine.SWORDSMAN, Rarity.MYTHIC, "Sword Saint"),
    /** Mythic archer. */
    STAR_ARCHER(UnitLine.ARCHER, Rarity.MYTHIC, "Star Archer"),
    /** Mythic mage. */
    VOID_SAGE(UnitLine.MAGE, Rarity.MYTHIC, "Void Sage"),
    /** Mythic support. */
    GODDESS(UnitLine.SUPPORT, Rarity.MYTHIC, "Goddess");

    private final UnitLine line;
    private final Rarity rarity;
    private final String displayName;

    UnitType(UnitLine line, Rarity rarity, String displayName) {
        this.line = line;
        this.rarity = rarity;
        this.displayName = displayName;
    }

    /**
     * Returns the line this type belongs to.
     *
     * @return for example {@link UnitLine#SWORDSMAN} for {@link #KNIGHT}
     */
    public UnitLine getLine() {
        return line;
    }

    /**
     * Returns the gacha rarity.
     *
     * @return the rarity
     */
    public Rarity getRarity() {
        return rarity;
    }

    /**
     * Returns the name shown to the player.
     *
     * @return for example {@code "Sword Saint"}
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the sprite key: {@code "unit/"} plus the constant name in lower case.
     *
     * @return for example {@code "unit/sword_saint"}
     */
    public String getSpriteKey() {
        return "unit/" + name().toLowerCase();
    }

    /**
     * Returns the price of a new level 1 unit of this kind: the line's base cost times
     * the rarity's cost multiplier, rounded.
     *
     * @return the price
     */
    public int getCost() {
        return (int) Math.round(line.getBaseCost() * rarity.getCostMultiplier());
    }

    /**
     * Returns the damage per hit of a new level 1 unit of this kind.
     *
     * @return the line's base damage times the rarity's attack multiplier, rounded
     */
    public int getDamage() {
        return (int) Math.round(line.getBaseDamage() * rarity.getAttackMultiplier());
    }

    /**
     * Returns the type of the given line and rarity.
     *
     * @param line   the line
     * @param rarity the rarity
     * @return the matching type, never {@code null}
     * @throws IllegalArgumentException if either is null
     */
    public static UnitType of(UnitLine line, Rarity rarity) {
        if (line == null || rarity == null) {
            throw new IllegalArgumentException("line and rarity must not be null");
        }
        for (UnitType type : values()) {
            if (type.line == line && type.rarity == rarity) {
                return type;
            }
        }
        throw new IllegalStateException("no type for " + line + " " + rarity);
    }

    /**
     * Checks that a type belongs to a line. Used by the unit constructors.
     *
     * @param type the type to check
     * @param line the line it must belong to
     * @return {@code type}, so it can be used inside {@code super(...)}
     * @throws IllegalArgumentException if {@code type} is null or from another line
     */
    static UnitType checkLine(UnitType type, UnitLine line) {
        if (type == null || type.line != line) {
            throw new IllegalArgumentException(type + " is not a " + line + " type");
        }
        return type;
    }

    /**
     * Creates a new level 1 unit of this kind.
     *
     * @param x x of the centre in map pixels
     * @param y y of the centre in map pixels
     * @return a new unit, never {@code null}
     */
    public Unit create(double x, double y) {
        // A switch on an enum is checked by the compiler: forgetting a case is an error.
        return switch (line) {
            case SWORDSMAN -> new Swordsman(x, y, this);
            case ARCHER -> new Archer(x, y, this);
            case MAGE -> new Mage(x, y, this);
            case SUPPORT -> new Support(x, y, this);
        };
    }
}
