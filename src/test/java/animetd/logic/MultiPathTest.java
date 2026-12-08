package animetd.logic;

import animetd.data.SpawnGroup;
import animetd.data.StageData;
import animetd.data.StageLoader;
import animetd.data.WaveData;
import animetd.entity.Enemy;
import animetd.entity.EnemyType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests stages with more than one road ("layers"): loading, spawning on the right road,
 * and blocking the tiles of every road.
 */
class MultiPathTest {

    /** Road 0 along row 1, road 1 along row 7. One NORMAL on each road. */
    private static final String TWO_ROADS = """
            { "name": "Two roads", "startMoney": 100,
              "paths": [ [[0, 96], [1280, 96]],
                         [[0, 480], [1280, 480]] ],
              "waves": [ { "groups": [
                  { "type": "NORMAL", "count": 1, "interval": 0 },
                  { "type": "FAST", "count": 1, "interval": 0, "path": 1 } ] } ] }
            """;

    @Test
    @DisplayName("\"paths\" is read into a list of roads; a missing \"path\" index means road 0")
    void loadsPaths() {
        StageData stage = StageLoader.fromJson(TWO_ROADS);
        assertEquals("Two roads", stage.name());
        assertEquals(2, stage.paths().size());
        assertEquals(480, stage.paths().get(1)[0][1]);
        List<SpawnGroup> groups = stage.waves().get(0).groups();
        assertEquals(0, groups.get(0).path());
        assertEquals(1, groups.get(1).path());
    }

    @Test
    @DisplayName("The old single \"path\" key still works and becomes road 0")
    void oldPathKey() {
        StageData stage = StageLoader.fromJson("""
                { "startMoney": 0, "path": [[0, 32], [100, 32]],
                  "waves": [ { "groups": [ { "type": "NORMAL", "count": 1, "interval": 0 } ] } ] }
                """);
        assertEquals(1, stage.paths().size());
        assertEquals(100, stage.path()[1][0]);
    }

    @Test
    @DisplayName("A group pointing at a road that does not exist is rejected with its place")
    void badPathIndex() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson(TWO_ROADS.replace("\"path\": 1", "\"path\": 2")));
        assertEquals("wave 1 group 2: path 2 does not exist (the stage has 2)", e.getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson(TWO_ROADS.replace("\"path\": 1", "\"path\": -1")));
        assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson("{ \"startMoney\": 0, \"paths\": [],"
                        + " \"waves\": [ { \"groups\": [ { \"type\": \"NORMAL\", \"count\": 1 } ] } ] }"));
    }

    @Test
    @DisplayName("WaveManager hands out the road index with each enemy")
    void waveManagerGivesRoad() {
        WaveManager waves = new WaveManager(List.of(new WaveData(List.of(
                new SpawnGroup(EnemyType.TANK, 1, 0, 0, 1)))));
        waves.startNextWave();
        assertEquals(List.of(new SpawnRequest(EnemyType.TANK, 1)), waves.update(0.1, true));
    }

    @Test
    @DisplayName("Each enemy appears on its own road")
    void spawnsOnRightRoad() {
        GameState state = new GameState(StageLoader.fromJson(TWO_ROADS));
        assertEquals(2, state.getPaths().size());
        assertSame(state.getPaths().get(0), state.getPath());
        state.startNextWave();
        state.update(0.05);
        List<Enemy> enemies = state.getEnemies();
        assertEquals(2, enemies.size());
        assertEquals(EnemyType.NORMAL.create(state.getPath()).getClass(), enemies.get(0).getClass());
        assertSame(state.getPaths().get(0), enemies.get(0).getPath());
        assertSame(state.getPaths().get(1), enemies.get(1).getPath());
        assertEquals(480, enemies.get(1).getY(), 1e-9);
    }

    @Test
    @DisplayName("Tiles of every road are blocked for building")
    void blocksAllRoads() {
        GameState state = new GameState(StageLoader.fromJson(TWO_ROADS));
        for (int col = 0; col < 20; col++) {
            assertFalse(state.canPlace(col, 1), "road 0 at col " + col);
            assertFalse(state.canPlace(col, 7), "road 1 at col " + col);
            assertTrue(state.canPlace(col, 4), "grass at col " + col);
        }
    }
}
