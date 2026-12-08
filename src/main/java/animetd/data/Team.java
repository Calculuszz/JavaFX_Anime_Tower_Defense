package animetd.data;

import animetd.entity.Rarity;
import animetd.entity.UnitLine;
import animetd.entity.UnitType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The units the player brings into a stage: exactly 4 slots, one per {@link UnitLine}.
 *
 * <pre>
 * slot SWORDSMAN -> Knight      (any owned Swordsman-line type)
 * slot ARCHER    -> Archer
 * slot MAGE      -> Void Sage
 * slot SUPPORT   -> Support
 * </pre>
 *
 * <p>Rules: a slot only takes a type of its own line, and only a type the player owns.
 * The team is never empty: it starts with the 4 Common units and a slot can only be
 * changed, not cleared. So every team has all 4 lines.</p>
 */
public class Team {

    private final Map<UnitLine, UnitType> slots = new EnumMap<>(UnitLine.class);

    /**
     * Creates the starter team: the Common unit of every line.
     */
    public Team() {
        for (UnitLine line : UnitLine.values()) {
            slots.put(line, UnitType.of(line, Rarity.COMMON));
        }
    }

    /**
     * Puts a type into its line's slot.
     *
     * @param slot      the slot to change
     * @param type      the type to put there
     * @param inventory the player's units, to check that the type is owned
     * @throws IllegalArgumentException if anything is null, the type is from another line,
     *                                  or it is not owned
     */
    public void set(UnitLine slot, UnitType type, Inventory inventory) {
        if (slot == null || type == null || inventory == null) {
            throw new IllegalArgumentException("slot, type and inventory must not be null");
        }
        if (type.getLine() != slot) {
            throw new IllegalArgumentException(type + " cannot go in the " + slot + " slot");
        }
        if (!inventory.owns(type)) {
            throw new IllegalArgumentException(type + " is not owned");
        }
        slots.put(slot, type);
    }

    /**
     * Returns the type in a slot.
     *
     * @param slot the slot
     * @return the type, never {@code null}
     */
    public UnitType get(UnitLine slot) {
        return slots.get(slot);
    }

    /**
     * Returns whether a type is in the team. {@code GameState} uses this to allow placing.
     *
     * @param type the type
     * @return {@code true} if one of the 4 slots holds it
     */
    public boolean contains(UnitType type) {
        return type != null && slots.get(type.getLine()) == type;
    }

    /**
     * Returns the 4 types in line order (Swordsman, Archer, Mage, Support), for the
     * buttons of the stage screen.
     *
     * @return a new list of 4 types
     */
    public List<UnitType> getTypes() {
        return new ArrayList<>(slots.values());
    }

    /**
     * Returns a copy, so a running stage is not changed by later team edits.
     *
     * @return a new team with the same slots
     */
    public Team copy() {
        Team copy = new Team();
        copy.slots.putAll(slots);
        return copy;
    }
}
