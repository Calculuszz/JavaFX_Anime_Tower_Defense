package animetd.logic;

import animetd.data.ZoneData;
import animetd.data.ZoneType;
import animetd.entity.Unit;
import animetd.entity.UnitLine;
import animetd.util.Constants;

import java.util.List;

/**
 * The map as a grid of {@value Constants#MAP_COLS} x {@value Constants#MAP_ROWS} tiles of
 * {@value Constants#TILE_SIZE} pixels. It knows which tiles are road and which unit
 * stands on each tile.
 *
 * <p>Arrays are indexed {@code [row][col]}, like reading a table: row first, then column.
 * The public methods take {@code (col, row)}, the same order as {@code (x, y)}.</p>
 *
 * <p>Road tiles are worked out from the {@link Path}: walk along the road every
 * {@value #SAMPLE_STEP} pixels and mark the tile under each point. So the stage data only
 * stores the road once, and the road and the grid can never disagree.</p>
 */
public final class GridMap {

    /** Distance in pixels between two sample points when marking road tiles. */
    public static final double SAMPLE_STEP = 8;

    private final boolean[][] road = new boolean[Constants.MAP_ROWS][Constants.MAP_COLS];
    private final Unit[][] units = new Unit[Constants.MAP_ROWS][Constants.MAP_COLS];
    /** Placement zone of each tile, {@code null} for "no zone". */
    private final ZoneType[][] zones = new ZoneType[Constants.MAP_ROWS][Constants.MAP_COLS];
    /** {@code true} once any zone is added: from then on, tiles without a zone are scenery. */
    private boolean hasZones;

    /**
     * Creates the grid for a stage with one road.
     *
     * @param path the road enemies walk on
     * @throws IllegalArgumentException if {@code path} is null
     */
    public GridMap(Path path) {
        this(path == null ? null : List.of(path));
    }

    /**
     * Creates the grid and marks every tile that any of the roads passes through, so no
     * unit can be built on any road.
     *
     * @param paths the roads, at least one
     * @throws IllegalArgumentException if {@code paths} is null, empty or holds null
     */
    public GridMap(List<Path> paths) {
        if (paths == null || paths.isEmpty()) {
            throw new IllegalArgumentException("path must not be null");
        }
        for (Path path : paths) {
            if (path == null) {
                throw new IllegalArgumentException("path must not be null");
            }
            for (double d = 0; d < path.getLength(); d += SAMPLE_STEP) {
                markRoad(path.pointAt(d));
            }
            markRoad(path.pointAt(path.getLength()));   // the loop may stop just before the end
        }
    }

    private void markRoad(double[] point) {
        int col = (int) Math.floor(point[0] / Constants.TILE_SIZE);
        int row = (int) Math.floor(point[1] / Constants.TILE_SIZE);
        if (isInside(col, row)) {   // a road may start or end just outside the map
            road[row][col] = true;
        }
    }

    /**
     * Marks every tile of a zone rectangle. A later zone overwrites an earlier one where
     * they overlap, so a stage file can paint a big zone and then a smaller one on top.
     *
     * @param zone the rectangle and its type
     * @throws IllegalArgumentException if {@code zone} or its type is null
     */
    public void addZone(ZoneData zone) {
        if (zone == null || zone.type() == null) {
            throw new IllegalArgumentException("zone and its type must not be null");
        }
        for (int row = zone.minRow(); row <= zone.maxRow(); row++) {
            for (int col = zone.minCol(); col <= zone.maxCol(); col++) {
                if (isInside(col, row)) {
                    zones[row][col] = zone.type();
                    hasZones = true;
                }
            }
        }
    }

    /**
     * Returns the placement zone of a tile.
     *
     * @param col column
     * @param row row
     * @return the zone, or {@code null} if the tile has no zone or is outside the map
     */
    public ZoneType getZone(int col, int row) {
        return isInside(col, row) ? zones[row][col] : null;
    }

    /**
     * Returns whether the map has any zone. A map without zones (like the test stages)
     * lets every unit stand on every free tile, as before zones existed.
     *
     * @return {@code true} if at least one tile has a zone
     */
    public boolean hasZones() {
        return hasZones;
    }

    /**
     * Returns whether the zone of a tile lets a unit of this line stand there. Road and
     * taken tiles are not checked here.
     *
     * <pre>
     * map without zones          every tile    -> true
     * map with zones, no zone    scenery tile  -> false
     * map with zones, RANGED     Mage          -> true,  Swordsman -> false
     * </pre>
     *
     * @param col  column
     * @param row  row
     * @param line the unit's line
     * @return {@code true} if the unit's line may stand on this tile
     */
    public boolean zoneAllows(int col, int row, UnitLine line) {
        if (!hasZones) {
            return true;
        }
        ZoneType zone = getZone(col, row);
        return zone != null && zone.allows(line);
    }

    /**
     * Returns whether the tile exists on the map.
     *
     * @param col column, {@code 0} is the left edge
     * @param row row, {@code 0} is the top edge
     * @return {@code true} if {@code 0 <= col < MAP_COLS} and {@code 0 <= row < MAP_ROWS}
     */
    public boolean isInside(int col, int row) {
        return col >= 0 && col < Constants.MAP_COLS && row >= 0 && row < Constants.MAP_ROWS;
    }

    /**
     * Returns whether the road passes through the tile.
     *
     * @param col column
     * @param row row
     * @return {@code true} for a road tile, {@code false} otherwise or outside the map
     */
    public boolean isRoad(int col, int row) {
        return isInside(col, row) && road[row][col];
    }

    /**
     * Returns whether a unit can be placed on the tile: inside the map, not road, empty.
     *
     * @param col column
     * @param row row
     * @return {@code true} if a unit can be placed here
     */
    public boolean canPlace(int col, int row) {
        return isInside(col, row) && !road[row][col] && units[row][col] == null;
    }

    /**
     * Puts a unit on a tile.
     *
     * @param col  column
     * @param row  row
     * @param unit the unit to place
     * @throws IllegalArgumentException if {@code unit} is null
     * @throws IllegalStateException    if {@link #canPlace(int, int)} is {@code false}
     */
    public void occupy(int col, int row, Unit unit) {
        if (unit == null) {
            throw new IllegalArgumentException("unit must not be null");
        }
        if (!canPlace(col, row)) {
            throw new IllegalStateException("cannot place a unit on tile " + col + "," + row);
        }
        units[row][col] = unit;
    }

    /**
     * Frees a tile, for example after selling its unit. Does nothing for an empty tile.
     *
     * @param col column
     * @param row row
     * @throws IllegalArgumentException if the tile is outside the map
     */
    public void release(int col, int row) {
        if (!isInside(col, row)) {
            throw new IllegalArgumentException("tile outside the map: " + col + "," + row);
        }
        units[row][col] = null;
    }

    /**
     * Returns the unit on a tile. The GUI uses this when the player clicks a tile.
     *
     * @param col column
     * @param row row
     * @return the unit, or {@code null} if the tile is empty or outside the map
     */
    public Unit getUnitAt(int col, int row) {
        return isInside(col, row) ? units[row][col] : null;
    }

    /**
     * Returns the x in pixels of the centre of a column. Example: column 5 gives 352.
     *
     * @param col column
     * @return {@code col * TILE_SIZE + TILE_SIZE / 2}
     */
    public static double centerX(int col) {
        return col * Constants.TILE_SIZE + Constants.TILE_SIZE / 2.0;
    }

    /**
     * Returns the y in pixels of the centre of a row. Example: row 2 gives 160.
     *
     * @param row row
     * @return {@code row * TILE_SIZE + TILE_SIZE / 2}
     */
    public static double centerY(int row) {
        return row * Constants.TILE_SIZE + Constants.TILE_SIZE / 2.0;
    }
}
