package animetd.data;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests reading {@code "zones"} from stage JSON, and that bad zones fail at load time.
 */
class StageZonesTest {

    private static String stage(String zones) {
        return """
                { "startMoney": 300,
                  "path": [[0, 96], [1280, 96]],
                  "waves": [ { "groups": [ { "type": "NORMAL", "count": 1 } ] } ]
                  %s }
                """.formatted(zones);
    }

    @Test
    @DisplayName("No \"zones\" key: the stage has an empty zone list (old stages still load)")
    void noZones() {
        assertTrue(StageLoader.fromJson(stage("")).zones().isEmpty());
    }

    @Test
    @DisplayName("Zones are read with their type and corners in tiles")
    void readsZones() {
        StageData data = StageLoader.fromJson(stage("""
                , "zones": [ { "type": "SWORDSMAN_ONLY", "from": [2, 3], "to": [3, 4] },
                             { "type": "ARCHER_ONLY", "from": [6, 3], "to": [6, 4] } ]"""));
        assertEquals(2, data.zones().size());
        ZoneData first = data.zones().get(0);
        assertEquals(ZoneType.SWORDSMAN_ONLY, first.type());
        assertArrayEquals(new int[] {2, 3}, first.from());
        assertArrayEquals(new int[] {3, 4}, first.to());
        assertEquals(ZoneType.ARCHER_ONLY, data.zones().get(1).type());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        ", \"zones\": [ { \"type\": \"MAGE_ONLYY\", \"from\": [1, 1], \"to\": [2, 2] } ]",
        ", \"zones\": [ { \"from\": [1, 1], \"to\": [2, 2] } ]",
        ", \"zones\": [ { \"type\": \"ARCHER_ONLY\", \"from\": [1], \"to\": [2, 2] } ]",
        ", \"zones\": [ { \"type\": \"ARCHER_ONLY\", \"to\": [2, 2] } ]",
        ", \"zones\": [ { \"type\": \"ARCHER_ONLY\", \"from\": [-1, 0], \"to\": [2, 2] } ]",
        ", \"zones\": [ { \"type\": \"ARCHER_ONLY\", \"from\": [0, 0], \"to\": [20, 2] } ]",
        ", \"zones\": [ { \"type\": \"ARCHER_ONLY\", \"from\": [0, 0], \"to\": [2, 9] } ]"
    })
    @DisplayName("Unknown type, missing or short corner, or a tile outside the map is rejected")
    void badZones(String zones) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> StageLoader.fromJson(stage(zones)));
        assertTrue(e.getMessage().startsWith("zone 1"), e.getMessage());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    @DisplayName("stage1-3 have zones, and later stages have more zone tiles")
    void exampleStagesHaveZones(int number) {
        StageData data = StageLoader.load("/data/stage" + number + ".json");
        assertFalse(data.zones().isEmpty());
        if (number > 1) {
            StageData previous = StageLoader.load("/data/stage" + (number - 1) + ".json");
            assertTrue(zoneTiles(data) > zoneTiles(previous),
                    "stage" + number + " should have more zone tiles than stage" + (number - 1));
        }
    }

    private static int zoneTiles(StageData data) {
        int tiles = 0;
        for (ZoneData zone : data.zones()) {
            tiles += (zone.maxCol() - zone.minCol() + 1) * (zone.maxRow() - zone.minRow() + 1);
        }
        return tiles;
    }
}
