package animetd.data;

import animetd.entity.UnitLine;

import java.util.EnumSet;
import java.util.Set;

/**
 * A kind of placement zone on the map. On a stage with zones, a unit can only be placed
 * on a zone tile that lets its line in; every other tile is scenery.
 *
 * <pre>
 *            Swordsman  Archer  Mage  Support
 * MELEE        yes        no     no     yes      front line, touching the road
 * RANGED       no         yes    yes    yes      high ground, a step back from the road
 * no zone      no         no     no     no       (on a stage that has zones)
 * </pre>
 *
 * <p>Why each constant stores an {@link EnumSet}: the rule "who may stand here" sits
 * right next to the name, and {@code contains} on an EnumSet is just a bit check. Adding
 * a zone such as {@code MAGE_ONLY(EnumSet.of(UnitLine.MAGE))} is one line, with no
 * {@code if} or {@code switch} to update elsewhere.</p>
 */
public enum ZoneType {
    /** Front line: Swordsman and Support. */
    MELEE(EnumSet.of(UnitLine.SWORDSMAN, UnitLine.SUPPORT)),
    /** High ground: Archer, Mage and Support. */
    RANGED(EnumSet.of(UnitLine.ARCHER, UnitLine.MAGE, UnitLine.SUPPORT));

    private final Set<UnitLine> allowedLines;

    ZoneType(Set<UnitLine> allowedLines) {
        this.allowedLines = allowedLines;
    }

    /**
     * Returns the lines that may be placed in this zone.
     *
     * @return a copy, so callers cannot change the rule
     */
    public Set<UnitLine> getAllowedLines() {
        return EnumSet.copyOf(allowedLines);
    }

    /**
     * Returns whether a unit of this line may be placed in this zone. Example:
     * {@code RANGED.allows(UnitLine.MAGE)} is {@code true},
     * {@code MELEE.allows(UnitLine.MAGE)} is {@code false}.
     *
     * @param line the unit's line
     * @return {@code true} if the line is one of the zone's lines
     */
    public boolean allows(UnitLine line) {
        return allowedLines.contains(line);
    }
}
