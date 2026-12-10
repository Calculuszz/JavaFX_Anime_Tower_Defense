package animetd.data;

/**
 * One rectangle of placement zone read from a stage file, in tiles (not pixels). Both
 * corners are included, and they may be given in any order.
 *
 * <pre>
 * { "type": "SWORDSMAN_ONLY", "from": [2, 2], "to": [4, 3] }
 *
 *        col 2  3  4
 * row 2:     S  S  S      6 tiles: columns 2..4, rows 2..3
 * row 3:     S  S  S
 * </pre>
 *
 * <p>Why tiles: the GUI and {@code placeUnit} both think in {@code (col, row)}, so a
 * zone in tiles can be checked with no maths and cannot cut a tile in half.</p>
 *
 * @param type which units the zone takes
 * @param from one corner as {@code [col, row]}
 * @param to   the opposite corner as {@code [col, row]}
 */
public record ZoneData(ZoneType type, int[] from, int[] to) {

    /** @return the leftmost column of the rectangle */
    public int minCol() {
        return Math.min(from[0], to[0]);
    }

    /** @return the rightmost column of the rectangle */
    public int maxCol() {
        return Math.max(from[0], to[0]);
    }

    /** @return the top row of the rectangle */
    public int minRow() {
        return Math.min(from[1], to[1]);
    }

    /** @return the bottom row of the rectangle */
    public int maxRow() {
        return Math.max(from[1], to[1]);
    }
}
