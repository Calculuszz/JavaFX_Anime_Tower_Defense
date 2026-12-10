package animetd.logic;

import animetd.data.StageLoader;
import animetd.data.ZoneData;
import animetd.data.ZoneType;
import animetd.entity.UnitLine;
import animetd.entity.UnitType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests zones on the map, with the example from the plan:
 *
 * <pre>
 *    col: 0 1 2 3 4 5 6 7
 * row 1:  = = = = = = = =     road
 * row 2:  . . M M . . R .     M = MELEE  (2..3, 2..3)   Swordsman, Support
 * row 3:  . . M M . . R .     R = RANGED (6, 2..3)      Archer, Mage, Support
 *                             . = scenery: nobody, because this stage has zones
 * </pre>
 */
class ZonePlacementTest {

    private static final String STAGE = """
            { "startMoney": 2000,
              "path": [[0, 96], [1280, 96]],
              "waves": [ { "groups": [ { "type": "NORMAL", "count": 1 } ] } ],
              "zones": [ { "type": "MELEE", "from": [2, 2], "to": [3, 3] },
                         { "type": "RANGED", "from": [6, 2], "to": [6, 3] } ] }
            """;

    private GameState state;

    @BeforeEach
    void setUp() {
        state = new GameState(StageLoader.fromJson(STAGE));
    }

    @Test
    @DisplayName("getZone: zone tiles give their type, scenery and outside give null")
    void getZone() {
        assertTrue(state.hasZones());
        assertEquals(ZoneType.MELEE, state.getZone(2, 2));
        assertEquals(ZoneType.MELEE, state.getZone(3, 3));
        assertEquals(ZoneType.RANGED, state.getZone(6, 3));
        assertNull(state.getZone(4, 2));
        assertNull(state.getZone(-1, 2));
    }

    @Test
    @DisplayName("Each line only stands in the zones that take it")
    void whoStandsWhere() {
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.SWORDSMAN, 2, 2));
        assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(UnitType.SWORDSMAN, 6, 2));
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.ARCHER, 6, 2));
        assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(UnitType.ARCHER, 3, 2));
        assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(UnitType.MAGE, 3, 2));
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.MAGE, 6, 3));
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.SUPPORT, 3, 2));
    }

    @Test
    @DisplayName("Scenery tiles (no zone) take nobody on a stage with zones")
    void sceneryTakesNobody() {
        for (UnitType type : new UnitType[] {UnitType.SWORDSMAN, UnitType.ARCHER,
                UnitType.MAGE, UnitType.SUPPORT}) {
            assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(type, 4, 2), type.name());
        }
        assertTrue(state.getUnits().isEmpty());
    }

    @Test
    @DisplayName("Higher rarities follow their line: Knight fits MELEE, Sorcerer fits RANGED")
    void rarityFollowsLine() {
        assertTrue(state.canPlace(UnitType.KNIGHT, 2, 2));
        assertFalse(state.canPlace(UnitType.SORCERER, 2, 2));
        assertTrue(state.canPlace(UnitType.SORCERER, 6, 2));
    }

    @Test
    @DisplayName("WRONG_ZONE costs no money and places nothing")
    void wrongZoneIsFree() {
        int money = state.getMoney();
        state.placeUnit(UnitType.ARCHER, 3, 3);
        assertEquals(money, state.getMoney());
        assertNull(state.getUnitAt(3, 3));
    }

    @Test
    @DisplayName("Order of checks: road wins over zone, zone wins over occupied and money")
    void checkOrder() {
        assertEquals(PlaceResult.NOT_BUILDABLE, state.placeUnit(UnitType.ARCHER, 2, 1));
        state.placeUnit(UnitType.SWORDSMAN, 2, 2);
        assertEquals(PlaceResult.WRONG_ZONE, state.placeUnit(UnitType.ARCHER, 2, 2));

        GameState poor = new GameState(StageLoader.fromJson(STAGE.replace("2000", "0")));
        assertEquals(PlaceResult.WRONG_ZONE, poor.placeUnit(UnitType.ARCHER, 2, 2));
        assertEquals(PlaceResult.NOT_ENOUGH_MONEY, poor.placeUnit(UnitType.SWORDSMAN, 2, 2));
    }

    @Test
    @DisplayName("canPlace(type, col, row) checks road, unit and zone; canPlace(col, row) ignores zones")
    void canPlaceWithType() {
        assertTrue(state.canPlace(UnitType.SWORDSMAN, 2, 2));
        assertFalse(state.canPlace(UnitType.ARCHER, 2, 2));
        assertFalse(state.canPlace(UnitType.MAGE, 4, 2));    // scenery
        assertTrue(state.canPlace(4, 2));                    // free and not road
        assertFalse(state.canPlace(UnitType.SWORDSMAN, 2, 1)); // road
        state.placeUnit(UnitType.SWORDSMAN, 2, 2);
        assertFalse(state.canPlace(UnitType.SWORDSMAN, 2, 2)); // taken
        assertThrows(IllegalArgumentException.class, () -> state.canPlace(null, 2, 2));
    }

    @Test
    @DisplayName("A later zone overwrites an earlier one where they overlap")
    void laterZoneWins() {
        GridMap grid = new GridMap(state.getPaths());
        assertFalse(grid.hasZones());
        grid.addZone(new ZoneData(ZoneType.MELEE, new int[] {0, 3}, new int[] {5, 5}));
        grid.addZone(new ZoneData(ZoneType.RANGED, new int[] {2, 4}, new int[] {3, 4}));
        assertTrue(grid.hasZones());
        assertEquals(ZoneType.MELEE, grid.getZone(2, 3));
        assertEquals(ZoneType.RANGED, grid.getZone(2, 4));
        assertFalse(grid.zoneAllows(9, 7, UnitLine.MAGE));   // scenery once zones exist
        assertThrows(IllegalArgumentException.class, () -> grid.addZone(null));
    }

    @Test
    @DisplayName("A stage without zones lets every unit stand on every free tile (as before zones)")
    void noZonesStage() {
        GameState empty = new GameState();
        empty.addMoney(1000);
        assertFalse(empty.hasZones());
        assertNull(empty.getZone(2, 3));
        assertEquals(PlaceResult.OK, empty.placeUnit(UnitType.MAGE, 2, 3));
    }
}
