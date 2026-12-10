package animetd.logic;

import animetd.data.StageLoader;
import animetd.data.ZoneType;
import animetd.entity.Mage;
import animetd.entity.Swordsman;
import animetd.util.Constants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the zones in every stage follow the design rules, so nobody can paint zones
 * at random in a stage file without a test failing.
 *
 * <pre>
 * Rule 1  MELEE = front line: every MELEE tile touches the road (sword range 80 px is
 *         about one tile, so a Swordsman further away could never hit anything).
 * Rule 2  RANGED = high ground: every RANGED tile sees at least 40% as much road as the
 *         best tile on the map, within Mage.RANGE (Mage and Archer share RANGED tiles; Mage.RANGE is used so the rule does not move when Archer is rebalanced).
 * Rule 3  Difficulty grows: each stage has fewer zone tiles than the one before, and
 *         their quality never goes up. Quality = how much road the best zone tiles see
 *         compared with the best tiles of the whole map (5 MELEE tiles in sword range,
 *         8 RANGED tiles in Mage range, because the limits are 5 and 5 + 3).
 * </pre>
 *
 * <p>"How much road a tile sees" = how many points, sampled every 8 px along every road,
 * lie within the range of the tile's centre.</p>
 */
class ZoneDesignTest {

    private static GameState stage(int number) {
        return new GameState(StageLoader.load("/data/stage" + number + ".json"));
    }

    /** Counts road sample points within {@code range} of the centre of a tile. */
    static int roadSeen(GameState state, int col, int row, double range) {
        double cx = GridMap.centerX(col);
        double cy = GridMap.centerY(row);
        int seen = 0;
        for (Path path : state.getPaths()) {
            for (double d = 0; d <= path.getLength(); d += GridMap.SAMPLE_STEP) {
                double[] p = path.pointAt(d);
                if (Math.hypot(p[0] - cx, p[1] - cy) <= range) {
                    seen++;
                }
            }
        }
        return seen;
    }

    private static List<int[]> freeTiles(GameState state) {
        List<int[]> tiles = new ArrayList<>();
        for (int row = 0; row < Constants.MAP_ROWS; row++) {
            for (int col = 0; col < Constants.MAP_COLS; col++) {
                if (state.canPlace(col, row)) {   // fresh stage: only road is not placeable
                    tiles.add(new int[] {col, row});
                }
            }
        }
        return tiles;
    }

    private static boolean touchesRoad(GameState state, int col, int row) {
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : around) {
            int c = col + d[0];
            int r = row + d[1];
            if (c >= 0 && c < Constants.MAP_COLS && r >= 0 && r < Constants.MAP_ROWS
                    && !state.canPlace(c, r)) {
                return true;
            }
        }
        return false;
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8})
    @DisplayName("Rule 1: every MELEE tile touches the road")
    void meleeZonesAreFrontLine(int number) {
        GameState state = stage(number);
        for (int[] t : freeTiles(state)) {
            if (state.getZone(t[0], t[1]) == ZoneType.MELEE) {
                assertTrue(touchesRoad(state, t[0], t[1]),
                        "stage" + number + " MELEE tile " + t[0] + "," + t[1] + " is not next to the road");
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8})
    @DisplayName("Rule 2: every RANGED tile sees at least 40% of the road of the best tile")
    void rangedZonesAreHighGround(int number) {
        GameState state = stage(number);
        List<int[]> tiles = freeTiles(state);
        int best = 0;
        for (int[] t : tiles) {
            best = Math.max(best, roadSeen(state, t[0], t[1], Mage.RANGE));
        }
        for (int[] t : tiles) {
            if (state.getZone(t[0], t[1]) == ZoneType.RANGED) {
                int seen = roadSeen(state, t[0], t[1], Mage.RANGE);
                assertTrue(seen * 5 >= best * 2, "stage" + number + " RANGED tile " + t[0] + ","
                        + t[1] + " sees " + seen + " road points, best tile sees " + best);
            }
        }
    }

    /** Sum of the {@code n} largest values. */
    private static int topSum(List<Integer> values, int n) {
        values.sort(Comparator.reverseOrder());
        int sum = 0;
        for (int i = 0; i < Math.min(n, values.size()); i++) {
            sum += values.get(i);
        }
        return sum;
    }

    /** Quality of a stage's zones, from 0 to 1 (see rule 3). */
    static double zoneQuality(GameState state) {
        List<Integer> meleeZone = new ArrayList<>();
        List<Integer> meleeAll = new ArrayList<>();
        List<Integer> rangedZone = new ArrayList<>();
        List<Integer> rangedAll = new ArrayList<>();
        for (int[] t : freeTiles(state)) {
            int arrow = roadSeen(state, t[0], t[1], Mage.RANGE);
            rangedAll.add(arrow);
            if (touchesRoad(state, t[0], t[1])) {
                meleeAll.add(roadSeen(state, t[0], t[1], Swordsman.RANGE));
            }
            ZoneType zone = state.getZone(t[0], t[1]);
            if (zone == ZoneType.MELEE) {
                meleeZone.add(roadSeen(state, t[0], t[1], Swordsman.RANGE));
            } else if (zone == ZoneType.RANGED) {
                rangedZone.add(arrow);
            }
        }
        double melee = (double) topSum(meleeZone, 5) / topSum(meleeAll, 5);
        double ranged = (double) topSum(rangedZone, 8) / topSum(rangedAll, 8);
        return (melee + ranged) / 2;
    }

    private static int zoneTiles(GameState state) {
        int count = 0;
        for (int[] t : freeTiles(state)) {
            if (state.getZone(t[0], t[1]) != null) {
                count++;
            }
        }
        return count;
    }

    @Test
    @DisplayName("Rule 3: each stage has fewer zone tiles, and their quality never goes up")
    void difficultyGrows() {
        int previousTiles = Integer.MAX_VALUE;
        double previousQuality = 2;
        StringBuilder report = new StringBuilder("[zones] tiles/quality:");
        for (int number = 1; number <= 8; number++) {
            GameState state = stage(number);
            int tiles = zoneTiles(state);
            double quality = zoneQuality(state);
            report.append(String.format(" stage%d=%d/%.0f%%", number, tiles, quality * 100));
            assertTrue(tiles < previousTiles, "stage" + number + " has " + tiles
                    + " zone tiles, not fewer than the stage before (" + previousTiles + ")");
            assertTrue(quality <= previousQuality + 0.01, "stage" + number + " zone quality "
                    + quality + " is higher than the stage before (" + previousQuality + ")");
            previousTiles = tiles;
            previousQuality = quality;
        }
        System.out.println(report);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8})
    @DisplayName("Every stage has room for every limit: MELEE >= 5 + 2, RANGED >= 5 + 3")
    void roomForLimits(int number) {
        GameState state = stage(number);
        int melee = 0;
        int ranged = 0;
        for (int[] t : freeTiles(state)) {
            ZoneType zone = state.getZone(t[0], t[1]);
            if (zone == ZoneType.MELEE) {
                melee++;
            } else if (zone == ZoneType.RANGED) {
                ranged++;
            }
        }
        assertTrue(melee >= 5 && ranged >= 8 && melee + ranged >= 5 + 5 + 3 + 2,
                "stage" + number + ": MELEE " + melee + ", RANGED " + ranged);
    }
}
