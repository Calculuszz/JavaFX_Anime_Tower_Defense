package animetd.data;

import animetd.entity.EnemyType;
import animetd.logic.Path;
import animetd.util.Constants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests all 8 campaign stages: names, order, gem rewards, valid orthogonal roads,
 * 10 waves with Boss only on Wave 10, and strictly increasing total enemy HP.
 */
class StageIdTest {

    @Test
    @DisplayName("Eight stages in order with names, numbers, gem rewards and next()")
    void values() {
        assertEquals(8, StageId.values().length);
        assertEquals("Forest Road", StageId.STAGE_1.getName());
        assertEquals("Sakura Shrine", StageId.STAGE_2.getName());
        assertEquals("Snake Valley", StageId.STAGE_3.getName());
        assertEquals("Demon Gate", StageId.STAGE_8.getName());
        assertEquals(1, StageId.STAGE_1.getNumber());
        assertEquals(8, StageId.STAGE_8.getNumber());
        assertEquals(100, StageId.STAGE_1.getGemReward());
        assertEquals(400, StageId.STAGE_8.getGemReward());
        assertEquals(StageId.STAGE_2, StageId.STAGE_1.next());
        assertNull(StageId.STAGE_8.next());
    }

    @ParameterizedTest
    @EnumSource(StageId.class)
    @DisplayName("Every stage file loads with its name and 10 waves, the boss only in wave 10")
    void loads(StageId id) {
        StageData stage = id.load();
        assertEquals(id.getName(), stage.name());
        assertEquals(Constants.WAVES_PER_STAGE, stage.waves().size());
        for (int w = 0; w < stage.waves().size(); w++) {
            boolean boss = stage.waves().get(w).groups().stream()
                    .anyMatch(g -> g.type() == EnemyType.BOSS);
            assertEquals(w == Constants.WAVES_PER_STAGE - 1, boss, id + " wave " + (w + 1));
        }
    }

    @ParameterizedTest
    @EnumSource(StageId.class)
    @DisplayName("Every road stays on the map, starts at an edge, and only goes straight")
    void roadsAreClean(StageId id) {
        StageData stage = id.load();
        assertTrue(stage.paths().size() >= 1 && stage.paths().size() <= 3, id + " road count");
        for (double[][] road : stage.paths()) {
            for (double[] p : road) {
                assertTrue(p[0] >= 0 && p[0] <= Constants.MAP_WIDTH, id + " x " + p[0]);
                assertTrue(p[1] >= 0 && p[1] <= Constants.MAP_HEIGHT, id + " y " + p[1]);
            }
            double[] start = road[0];
            assertTrue(start[0] == 0 || start[1] == 0 || start[1] == Constants.MAP_HEIGHT,
                    id + " road must enter from an edge");
            double[] end = road[road.length - 1];
            assertEquals(Constants.MAP_WIDTH, end[0], id + " road must end at the base (right edge)");
            for (int i = 1; i < road.length; i++) {
                boolean straight = road[i][0] == road[i - 1][0] || road[i][1] == road[i - 1][1];
                assertTrue(straight, id + " segment " + i + " is diagonal");
            }
        }
    }

    @Test
    @DisplayName("Stages get harder in order from Stage 1 to Stage 8")
    void harderInOrder() {
        StageId[] all = StageId.values();
        int prevHp = totalEnemyHp(all[0].load());
        for (int i = 1; i < all.length; i++) {
            int currHp = totalEnemyHp(all[i].load());
            assertTrue(currHp > prevHp, all[i - 1] + " (" + prevHp + ") < " + all[i] + " (" + currHp + ")");
            prevHp = currHp;
        }
    }

    /** Sum of the starting HP of every enemy the waves send. */
    static int totalEnemyHp(StageData stage) {
        Path anyRoad = new Path(stage.path());
        int total = 0;
        for (WaveData wave : stage.waves()) {
            for (SpawnGroup g : wave.groups()) {
                total += g.type().create(anyRoad).getMaxHp() * g.count();
            }
        }
        return total;
    }
}
