package animetd.data;

import animetd.entity.EnemyType;
import animetd.logic.GridMap;
import animetd.logic.Path;
import animetd.util.Constants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests reading stage JSON with Gson, and that wrong files fail with a clear message.
 */
class StageLoaderTest {

    private static final String SMALL = """
            {
              "startMoney": 300,
              "path": [[0, 96], [640, 96]],
              "waves": [
                { "groups": [ { "type": "NORMAL", "count": 5, "interval": 1.5 } ] },
                { "groups": [ { "type": "NORMAL", "count": 6, "interval": 1.2 },
                              { "type": "FAST", "count": 3, "interval": 1.0, "delay": 8 } ] }
              ]
            }
            """;

    @Test
    @DisplayName("JSON text becomes records with the same values")
    void readsSmallStage() {
        StageData stage = StageLoader.fromJson(SMALL);
        assertEquals(300, stage.startMoney());
        assertEquals(2, stage.path().length);
        assertEquals(640, stage.path()[1][0]);
        assertEquals(2, stage.waves().size());
        SpawnGroup fast = stage.waves().get(1).groups().get(1);
        assertEquals(new SpawnGroup(EnemyType.FAST, 3, 1.0, 8), fast);
    }

    @Test
    @DisplayName("A missing delay is read as 0")
    void missingDelayIsZero() {
        SpawnGroup first = StageLoader.fromJson(SMALL).waves().get(0).groups().get(0);
        assertEquals(0, first.delay());
    }

    @Test
    @DisplayName("stage1.json loads: 300 money, 10 waves, the boss comes in wave 10")
    void stageOne() {
        StageData stage = StageLoader.load("/data/stage1.json");
        assertEquals(300, stage.startMoney());
        assertEquals(Constants.WAVES_PER_STAGE, stage.waves().size());
        assertTrue(stage.waves().get(9).groups().stream()
                .anyMatch(g -> g.type() == EnemyType.BOSS));
        for (int w = 0; w < 9; w++) {
            assertFalse(stage.waves().get(w).groups().stream()
                    .anyMatch(g -> g.type() == EnemyType.BOSS), "no boss before wave 10");
        }
        assertTrue(hasEnemyType(stage, EnemyType.SHIELD), "stage1 should contain SHIELD");
        assertTrue(hasEnemyType(stage, EnemyType.HEALER), "stage1 should contain HEALER");
        assertTrue(hasEnemyType(stage, EnemyType.SPLITTER), "stage1 should contain SPLITTER");
    }

    private static boolean hasEnemyType(StageData stage, EnemyType type) {
        for (var wave : stage.waves()) {
            for (SpawnGroup group : wave.groups()) {
                if (group.type() == type) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    @DisplayName("stage1.json's road stays inside the map and blocks its tiles")
    void stageOneRoad() {
        StageData stage = StageLoader.load("/data/stage1.json");
        for (double[] p : stage.path()) {
            assertTrue(p[0] >= 0 && p[0] <= Constants.MAP_WIDTH, "x " + p[0]);
            assertTrue(p[1] >= 0 && p[1] <= Constants.MAP_HEIGHT, "y " + p[1]);
        }
        GridMap grid = new GridMap(new Path(stage.path()));
        assertTrue(grid.isRoad(0, 1));
        assertFalse(grid.canPlace(0, 1));
    }

    @Test
    @DisplayName("A missing file says which file")
    void missingFile() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> StageLoader.load("/data/nope.json"));
        assertTrue(e.getMessage().contains("/data/nope.json"));
    }

    @Test
    @DisplayName("Broken JSON and wrong values are rejected with the place of the mistake")
    void badValues() {
        assertThrows(IllegalArgumentException.class, () -> StageLoader.fromJson("{ not json"));
        assertThrows(IllegalArgumentException.class, () -> StageLoader.fromJson(""));
        assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson(SMALL.replace("300", "-1")));
        assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson(SMALL.replace("[[0, 96], [640, 96]]", "[[0, 96]]")));

        IllegalArgumentException count = assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson(SMALL.replace("\"count\": 3", "\"count\": 0")));
        assertEquals("wave 2 group 2: count must be at least 1", count.getMessage());

        IllegalArgumentException type = assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson(SMALL.replace("\"FAST\"", "\"FASTT\"")));
        assertEquals("wave 2 group 2: unknown or missing enemy type", type.getMessage());

        assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson(SMALL.replace("\"delay\": 8", "\"delay\": -1")));
        assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson("{ \"startMoney\": 1, \"path\": [[0,0],[1,1]], \"waves\": [] }"));
    }
}
