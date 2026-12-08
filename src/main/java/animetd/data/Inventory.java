package animetd.data;

import animetd.entity.Rarity;
import animetd.entity.UnitLine;
import animetd.entity.UnitType;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The unit types the player owns. Each type is owned once: pulling a type again from the
 * gacha is a duplicate and gives gems back instead (see {@link GachaPool}).
 *
 * <p>A new player owns the starter pack: the Common unit of all 4 lines.</p>
 *
 * <p>Why an {@link EnumSet}: a set cannot hold the same type twice, and an EnumSet of an
 * enum is stored as bits, so it is fast and keeps the enum's order.</p>
 */
public class Inventory {

    private final Set<UnitType> owned = EnumSet.noneOf(UnitType.class);

    /**
     * Creates an empty inventory.
     */
    public Inventory() {
        // Starts empty.
    }

    /**
     * Creates an inventory holding the starter pack (4 Common units).
     *
     * @return a new inventory
     */
    public static Inventory starter() {
        Inventory inventory = new Inventory();
        for (UnitLine line : UnitLine.values()) {
            inventory.add(UnitType.of(line, Rarity.COMMON));
        }
        return inventory;
    }

    /**
     * Adds a type.
     *
     * @param type the type to add
     * @return {@code true} if it is new, {@code false} if it was already owned (a duplicate)
     * @throws IllegalArgumentException if {@code type} is null
     */
    public boolean add(UnitType type) {
        if (type == null) {
            throw new IllegalArgumentException("type must not be null");
        }
        return owned.add(type);
    }

    /**
     * Returns whether the player owns a type.
     *
     * @param type the type
     * @return {@code true} if owned
     */
    public boolean owns(UnitType type) {
        return type != null && owned.contains(type);
    }

    /**
     * Returns the owned types in enum order (Commons first, then Rares and so on).
     *
     * @return an unmodifiable copy
     */
    public List<UnitType> getOwned() {
        return List.copyOf(owned);
    }

    /**
     * Returns the owned types of one line, for a team slot's choice list.
     *
     * @param line the line
     * @return owned types of that line, Common first
     */
    public List<UnitType> getOwned(UnitLine line) {
        return owned.stream().filter(t -> t.getLine() == line).toList();
    }

    /**
     * Returns how many types are owned.
     *
     * @return from 4 (starter pack) to 16
     */
    public int size() {
        return owned.size();
    }
}
