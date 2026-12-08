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
 * Tests the list of stages and checks every stage file: it loads, has 10 waves, its
 * roads stay on the map and only go straight, and the stages get harder in order.
 */
class StageIdTest {

    @Test
    @DisplayName("Three stages in order with names, numbers, gem rewards and next()")
    void values() {
        assertEquals(3, StageId.values().length);
        assertEquals("Forest Road", StageId.STAGE_1.getName());
        assertEquals("Snake Valley", StageId.STAGE_2.getName());
        assertEquals("Demon Gate", StageId.STAGE_3.getName());
        assertEquals(1, StageId.STAGE_1.getNumber());
        assertEquals(3, StageId.STAGE_3.getNumber());
        assertEquals(100, StageId.STAGE_1.getGemReward());
        assertEquals(150, StageId.STAGE_2.getGemReward());
        assertEquals(200, StageId.STAGE_3.getGemReward());
        assertEquals(StageId.STAGE_2, StageId.STAGE_1.next());
        assertEquals(StageId.STAGE_3, StageId.STAGE_2.next());
        assertNull(StageId.STAGE_3.next());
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
        assertEquals(id.getNumber(), stage.paths().size(), "stage N has N roads");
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
    @DisplayName("Later roads open later: stage 2 road 1 from wave 4, stage 3 road 2 from wave 3")
    void layersOpenLater() {
        assertEquals(4, firstWaveUsing(StageId.STAGE_2.load(), 1));
        assertEquals(1, firstWaveUsing(StageId.STAGE_3.load(), 1));
        assertEquals(3, firstWaveUsing(StageId.STAGE_3.load(), 2));
        long bosses = StageId.STAGE_3.load().waves().get(9).groups().stream()
                .filter(g -> g.type() == EnemyType.BOSS)
                .peek(g -> assertTrue(g.path() == 0 || g.path() == 2))
                .mapToInt(SpawnGroup::count).sum();
        assertEquals(2, bosses);
    }

    @Test
    @DisplayName("Stages get harder: total enemy HP of stage 1 < stage 2 < stage 3")
    void harderInOrder() {
        int one = totalEnemyHp(StageId.STAGE_1.load());
        int two = totalEnemyHp(StageId.STAGE_2.load());
        int three = totalEnemyHp(StageId.STAGE_3.load());
        assertTrue(one < two && two < three, one + " < " + two + " < " + three);
    }

    private static int firstWaveUsing(StageData stage, int road) {
        for (int w = 0; w < stage.waves().size(); w++) {
            if (stage.waves().get(w).groups().stream().anyMatch(g -> g.path() == road)) {
                return w + 1;
            }
        }
        return -1;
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
