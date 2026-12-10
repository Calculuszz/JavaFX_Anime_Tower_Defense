package animetd.logic;

import animetd.data.StageLoader;
import animetd.data.ZoneData;
import animetd.data.ZoneType;
import animetd.entity.UnitLine;
import animetd.entity.UnitType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests class-only zones on the map, with the example from the plan:
 *
 * <pre>
 *    col: 0 1 2 3 4 5 6 7
 * row 1:  = = = = = = = =     road
 * row 3:  . . S S . . A .     S = SWORDSMAN_ONLY (2..3, 3..4)
 * row 4:  . . S S . . A .     A = ARCHER_ONLY    (6, 3..4)
 * </pre>
 */
class ZonePlacementTest {

    private static final String STAGE = """
            { "startMoney": 1000,
              "path": [[0, 96], [1280, 96]],
              "waves": [ { "groups": [ { "type": "NORMAL", "count": 1 } ] } ],
              "zones": [ { "type": "SWORDSMAN_ONLY", "from": [2, 3], "to": [3, 4] },
                         { "type": "ARCHER_ONLY", "from": [6, 3], "to": [6, 4] } ] }
            """;

    private GameState state;

    @BeforeEach
    void setUp() {
        state = new GameState(StageLoader.fromJson(STAGE));
    }

    @Test
    @DisplayName("getZone: zone tiles give their type, other tiles and outside give null")
    void getZone() {
        assertEquals(ZoneType.SWORDSMAN_ONLY, state.getZone(2, 3));
        assertEquals(ZoneType.SWORDSMAN_ONLY, state.getZone(3, 4));
        assertEquals(ZoneType.ARCHER_ONLY, state.getZone(6, 4));
        assertNull(state.getZone(4, 3));
        assertNull(state.getZone(-1, 3));
        assertNull(state.getZone(99, 3));
    }

    @Test
    @DisplayName("Example from the plan: Archer on S gets WRONG_ZONE, Archer on A and Mage on free are OK")
    void planExample() {
        assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(UnitType.ARCHER, 2, 3));
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.ARCHER, 6, 3));
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.MAGE, 4, 3));
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.SWORDSMAN, 2, 3));
    }

    @Test
    @DisplayName("Mage and Support are not allowed in either zone")
    void mageAndSupportKeptOut() {
        for (UnitType type : new UnitType[] {UnitType.MAGE, UnitType.SUPPORT}) {
            assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(type, 2, 3), type.name());
            assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(type, 6, 3), type.name());
        }
        assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(UnitType.SWORDSMAN, 6, 3));
    }

    @Test
    @DisplayName("Higher rarities follow their line: Knight fits S, Ranger fits A")
    void rarityFollowsLine() {
        GridMap grid = new GridMap(state.getPaths());
        grid.addZone(new ZoneData(ZoneType.SWORDSMAN_ONLY, new int[] {2, 3}, new int[] {3, 4}));
        assertTrue(grid.zoneAllows(2, 3, UnitType.KNIGHT.getLine()));
        assertFalse(grid.zoneAllows(2, 3, UnitType.RANGER.getLine()));
    }

    @Test
    @DisplayName("WRONG_ZONE costs no money and places nothing")
    void wrongZoneIsFree() {
        int money = state.getMoney();
        state.placeUnit(UnitType.ARCHER, 3, 4);
        assertEquals(money, state.getMoney());
        assertTrue(state.getUnits().isEmpty());
        assertNull(state.getUnitAt(3, 4));
    }

    @Test
    @DisplayName("Order of checks: road wins over zone, zone wins over occupied and money")
    void checkOrder() {
        assertEquals(PlaceResult.NOT_BUILDABLE, state.placeUnit(UnitType.ARCHER, 2, 1));
        state.placeUnit(UnitType.SWORDSMAN, 2, 3);
        assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(UnitType.ARCHER, 2, 3));

        GameState poor = new GameState(StageLoader.fromJson(STAGE.replace("1000", "0")));
        assertEquals(PlaceResult.WRONG_ZONE, poor.placeUnit(UnitType.ARCHER, 2, 3));
        assertEquals(PlaceResult.NOT_ENOUGH_MONEY, poor.placeUnit(UnitType.SWORDSMAN, 2, 3));
    }

    @Test
    @DisplayName("canPlace(type, col, row) checks road, unit and zone; canPlace(col, row) ignores zones")
    void canPlaceWithType() {
        assertTrue(state.canPlace(UnitType.SWORDSMAN, 2, 3));
        assertFalse(state.canPlace(UnitType.ARCHER, 2, 3));
        assertTrue(state.canPlace(2, 3));
        assertTrue(state.canPlace(UnitType.MAGE, 4, 3));
        assertFalse(state.canPlace(UnitType.SWORDSMAN, 2, 1));   // road
        state.placeUnit(UnitType.SWORDSMAN, 2, 3);
        assertFalse(state.canPlace(UnitType.SWORDSMAN, 2, 3));   // taken
        assertThrows(IllegalArgumentException.class, () -> state.canPlace(null, 2, 3));
    }

    @Test
    @DisplayName("A later zone overwrites an earlier one where they overlap")
    void laterZoneWins() {
        GridMap grid = new GridMap(state.getPaths());
        grid.addZone(new ZoneData(ZoneType.SWORDSMAN_ONLY, new int[] {0, 3}, new int[] {5, 5}));
        grid.addZone(new ZoneData(ZoneType.ARCHER_ONLY, new int[] {2, 4}, new int[] {3, 4}));
        assertEquals(ZoneType.SWORDSMAN_ONLY, grid.getZone(2, 3));
        assertEquals(ZoneType.ARCHER_ONLY, grid.getZone(2, 4));
        assertEquals(ZoneType.SWORDSMAN_ONLY, grid.getZone(4, 4));
        assertTrue(grid.zoneAllows(9, 7, UnitLine.MAGE));   // no zone: everyone
        assertThrows(IllegalArgumentException.class, () -> grid.addZone(null));
    }

    @Test
    @DisplayName("A stage without zones lets every unit stand everywhere (old stages unchanged)")
    void noZonesStage() {
        GameState empty = new GameState();
        empty.addMoney(1000);
        assertNull(empty.getZone(2, 3));
        assertEquals(PlaceResult.OK, empty.placeUnit(UnitType.MAGE, 2, 3));
    }
}
