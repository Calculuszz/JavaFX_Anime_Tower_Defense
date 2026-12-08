package animetd.logic;

import animetd.entity.Swordsman;
import animetd.entity.Unit;
import animetd.util.Constants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests road marking and placing units on tiles.
 *
 * <p>The road used here (the example from the plan):
 * <pre>
 * (0,96) ──▶ (640,96)          row 1, columns 0-10
 *               │               column 10, rows 1-5
 *            (640,352) ──▶ (1280,352)   row 5, columns 10-19
 * </pre>
 */
class GridMapTest {

    private final GridMap grid = new GridMap(new Path(new double[][] {
        {0, 96}, {640, 96}, {640, 352}, {1280, 352}
    }));

    @Test
    @DisplayName("Tiles under the road are road, the others are not")
    void roadTiles() {
        for (int col = 0; col <= 10; col++) {
            assertTrue(grid.isRoad(col, 1), "row 1 col " + col);
        }
        for (int row = 1; row <= 5; row++) {
            assertTrue(grid.isRoad(10, row), "col 10 row " + row);
        }
        for (int col = 10; col < Constants.MAP_COLS; col++) {
            assertTrue(grid.isRoad(col, 5), "row 5 col " + col);
        }
        assertFalse(grid.isRoad(0, 0));
        assertFalse(grid.isRoad(11, 1));
        assertFalse(grid.isRoad(9, 2));
        assertFalse(grid.isRoad(5, 8));
    }

    @Test
    @DisplayName("Units cannot go on the road, outside the map, or on a taken tile")
    void canPlace() {
        assertTrue(grid.canPlace(5, 2));
        assertFalse(grid.canPlace(5, 1));                  // road
        assertFalse(grid.canPlace(-1, 0));                 // outside
        assertFalse(grid.canPlace(Constants.MAP_COLS, 0)); // outside
        assertFalse(grid.canPlace(0, Constants.MAP_ROWS)); // outside

        Unit sword = new Swordsman(GridMap.centerX(5), GridMap.centerY(2));
        grid.occupy(5, 2, sword);
        assertFalse(grid.canPlace(5, 2));
        assertSame(sword, grid.getUnitAt(5, 2));
        assertThrows(IllegalStateException.class,
                () -> grid.occupy(5, 2, new Swordsman(0, 0)));
        assertThrows(IllegalStateException.class,
                () -> grid.occupy(5, 1, new Swordsman(0, 0)));
    }

    @Test
    @DisplayName("Releasing a tile makes it free again")
    void release() {
        grid.occupy(3, 3, new Swordsman(0, 0));
        grid.release(3, 3);
        assertNull(grid.getUnitAt(3, 3));
        assertTrue(grid.canPlace(3, 3));
        assertThrows(IllegalArgumentException.class, () -> grid.release(99, 0));
    }

    @Test
    @DisplayName("Tile centres: column 5 is x 352, row 2 is y 160")
    void centres() {
        assertEquals(352, GridMap.centerX(5));
        assertEquals(160, GridMap.centerY(2));
        assertEquals(32, GridMap.centerX(0));
    }

    @Test
    @DisplayName("Outside the map there is no unit and no road")
    void outside() {
        assertNull(grid.getUnitAt(-1, -1));
        assertFalse(grid.isRoad(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> new GridMap((Path) null));
    }
}
