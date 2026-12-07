package animetd.entity;

/**
 * How rare a unit is in the gacha. Rarer units are stronger or more special.
 *
 * <p>Why an enum: there are exactly four rarities. An enum makes a typo such as
 * {@code "LEGENDRY"} a compile error instead of a silent bug, which a String would allow.</p>
 */
public enum Rarity {
    /** Easy to get. */
    COMMON,
    /** Less common. */
    RARE,
    /** Hard to get. */
    EPIC,
    /** The rarest. */
    LEGENDARY
}
