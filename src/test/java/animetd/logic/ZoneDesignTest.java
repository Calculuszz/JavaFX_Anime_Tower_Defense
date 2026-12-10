package animetd.logic;

import animetd.data.StageLoader;
import animetd.data.ZoneType;
import animetd.entity.Archer;
import animetd.entity.Mage;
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
 * Checks that the zones in every stage follow the design rules, so nobody can paint zones at
 * random in a stage file without a test failing.
 *
 * <pre>
 * Rule 1  S = front line: every SWORDSMAN_ONLY tile touches the road (sword range 80 px
 *         is about one tile, so a Swordsman further away could never hit anything).
 * Rule 2  A = high ground: every ARCHER_ONLY tile sees at least 40% as much road as the
 *         best tile on the map, within Archer.RANGE.
 * Rule 3  Difficulty grows: of the 20 "golden" tiles (the most road within Mage.RANGE),
 *         each stage locks more into zones than the stage before (stage1 2, stage8 17).
 *         Locked golden tiles are lost to Mage and Support, so later stages are harder.
 * </pre>
 *
 * <p>"How much road a tile sees" = how many points, sampled every 8 px along every road,
 * lie within the range of the tile's centre.</p>
 */
class ZoneDesignTest {

    private static final int GOLDEN = 20;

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
    @DisplayName("Rule 1: every Swordsman zone tile touches the road")
    void swordsmanZonesAreFrontLine(int number) {
        GameState state = stage(number);
        for (int[] t : freeTiles(state)) {
            if (state.getZone(t[0], t[1]) == ZoneType.SWORDSMAN_ONLY) {
                assertTrue(touchesRoad(state, t[0], t[1]),
                        "stage" + number + " S tile " + t[0] + "," + t[1] + " is not next to the road");
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8})
    @DisplayName("Rule 2: every Archer zone tile sees at least 40% of the road of the best tile")
    void archerZonesAreHighGround(int number) {
        GameState state = stage(number);
        List<int[]> tiles = freeTiles(state);
        int best = 0;
        for (int[] t : tiles) {
            best = Math.max(best, roadSeen(state, t[0], t[1], Archer.RANGE));
        }
        for (int[] t : tiles) {
            if (state.getZone(t[0], t[1]) == ZoneType.ARCHER_ONLY) {
                int seen = roadSeen(state, t[0], t[1], Archer.RANGE);
                assertTrue(seen * 5 >= best * 2, "stage" + number + " A tile " + t[0] + "," + t[1]
                        + " sees " + seen + " road points, best tile sees " + best);
            }
        }
    }

    /** How many of the 10 tiles that see the most road (Mage range) are inside a zone. */
    static int goldenTilesLocked(GameState state) {
        List<int[]> tiles = freeTiles(state);
        tiles.sort(Comparator.comparingInt((int[] t) -> -roadSeen(state, t[0], t[1], Mage.RANGE)));
        int locked = 0;
        for (int[] t : tiles.subList(0, GOLDEN)) {
            if (state.getZone(t[0], t[1]) != null) {
                locked++;
            }
        }
        return locked;
    }

    @Test
    @DisplayName("Rule 3: every stage locks more golden tiles than the one before")
    void difficultyGrows() {
        int previous = -1;
        StringBuilder report = new StringBuilder("[zones] golden tiles locked of " + GOLDEN + ":");
        for (int number = 1; number <= 8; number++) {
            int locked = goldenTilesLocked(stage(number));
            report.append(" stage").append(number).append('=').append(locked);
            assertTrue(locked > previous, "stage" + number + " locks " + locked
                    + ", not more than the stage before (" + previous + ")");
            previous = locked;
        }
        System.out.println(report);
    }
}
