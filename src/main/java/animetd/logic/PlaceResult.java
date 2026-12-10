package animetd.logic;

/**
 * The answer to "place this unit here", so the GUI can tell the player why it failed.
 *
 * <p>Why an enum and not an exception: a player clicking a road tile or buying without
 * enough money is a normal part of a game, not a bug. An exception would force the GUI
 * to use try/catch on every click, and a {@code boolean} could not say what went wrong.</p>
 */
public enum PlaceResult {
    /** The unit was bought and placed. */
    OK,
    /** The player does not have enough money. */
    NOT_ENOUGH_MONEY,
    /** The tile is road or outside the map. */
    NOT_BUILDABLE,
    /** Another unit already stands on the tile. */
    OCCUPIED,
    /** The unit type is not in the team brought into this stage. */
    NOT_IN_TEAM,
    /** This unit's line already has as many units on the map as its limit allows. */
    LIMIT_REACHED,
    /**
     * The tile's zone does not take this unit (e.g. a Mage on a
     * {@link animetd.data.ZoneType#MELEE} tile), or the stage has zones and the tile has none.
     */
    WRONG_ZONE
}
