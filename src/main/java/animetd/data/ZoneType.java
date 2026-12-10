package animetd.data;

import animetd.entity.UnitLine;

/**
 * A kind of placement zone on the map. A tile with no zone accepts every unit; a tile in
 * a zone accepts only the one line the zone is made for.
 *
 * <pre>
 *                  Swordsman  Archer  Mage  Support
 * no zone            yes       yes    yes    yes
 * SWORDSMAN_ONLY     yes       no     no     no
 * ARCHER_ONLY        no        yes    no     no
 * </pre>
 *
 * <p>Why each constant stores its line (a constructor field) instead of a {@code switch}
 * in {@link #allows}: the rule "which line fits" sits right next to the name, and a new
 * zone such as {@code MAGE_ONLY(UnitLine.MAGE)} is one new line with no other change.</p>
 */
public enum ZoneType {
    /** Only Swordsmen may be placed here. */
    SWORDSMAN_ONLY(UnitLine.SWORDSMAN),
    /** Only Archers may be placed here. */
    ARCHER_ONLY(UnitLine.ARCHER);

    private final UnitLine allowedLine;

    ZoneType(UnitLine allowedLine) {
        this.allowedLine = allowedLine;
    }

    /**
     * Returns the one line that may be placed in this zone.
     *
     * @return for example {@link UnitLine#ARCHER} for {@link #ARCHER_ONLY}
     */
    public UnitLine getAllowedLine() {
        return allowedLine;
    }

    /**
     * Returns whether a unit of this line may be placed in this zone. Example:
     * {@code ARCHER_ONLY.allows(UnitLine.ARCHER)} is {@code true},
     * {@code ARCHER_ONLY.allows(UnitLine.MAGE)} is {@code false}.
     *
     * @param line the unit's line
     * @return {@code true} only for the zone's own line
     */
    public boolean allows(UnitLine line) {
        return line == allowedLine;
    }
}
