package animetd.entity;

/**
 * Which enemy in range a unit picks as its target.
 *
 * <p>Why let the player choose: different strategies need different targets. Hitting the
 * enemy in front stops leaks, hitting the strongest helps against tanks.</p>
 */
public enum TargetMode {
    /** The enemy that walked the furthest, the one closest to the base. */
    FIRST,
    /** The enemy with the most HP left. */
    STRONGEST,
    /** The enemy nearest to the unit. */
    CLOSEST
}
