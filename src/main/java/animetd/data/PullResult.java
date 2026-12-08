package animetd.data;

import animetd.entity.UnitType;

/**
 * What one gacha pull gave.
 *
 * @param type         the unit type pulled
 * @param duplicate    {@code true} if the player already owned it
 * @param gemsRefunded gems given back for a duplicate, {@code 0} for a new type
 * @param free         {@code true} if a free pull was used instead of gems
 */
public record PullResult(UnitType type, boolean duplicate, int gemsRefunded, boolean free) {
}
