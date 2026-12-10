package animetd.logic;

import animetd.entity.UnitLine;
import animetd.entity.UnitType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the per-line placement limit: Swordsman 7, Archer 7, Mage 3, Support 2.
 * Uses the empty stage, whose road runs along row 4, so rows 0 to 2 are free.
 */
class UnitLimitTest {

    private GameState richStage() {
        GameState state = new GameState();
        state.addMoney(100_000);
        return state;
    }

    @Test
    @DisplayName("Each line has the agreed limit")
    void limits() {
        GameState state = new GameState();
        assertEquals(7, state.getUnitLimit(UnitLine.SWORDSMAN));
        assertEquals(7, state.getUnitLimit(UnitLine.ARCHER));
        assertEquals(3, state.getUnitLimit(UnitLine.MAGE));
        assertEquals(2, state.getUnitLimit(UnitLine.SUPPORT));
    }

    @Test
    @DisplayName("3 Mages are fine, the 4th gives LIMIT_REACHED and costs nothing")
    void fourthMageRefused() {
        GameState state = richStage();
        for (int col = 0; col < 3; col++) {
            assertEquals(PlaceResult.OK, state.placeUnit(UnitType.MAGE, col, 0));
        }
        assertEquals(3, state.getPlacedCount(UnitLine.MAGE));

        int moneyBefore = state.getMoney();
        assertEquals(PlaceResult.LIMIT_REACHED, state.placeUnit(UnitType.MAGE, 3, 0));
        assertEquals(moneyBefore, state.getMoney());
        assertNull(state.getUnitAt(3, 0));
        assertEquals(3, state.getPlacedCount(UnitLine.MAGE));
    }

    @Test
    @DisplayName("Selling a unit frees its place under the limit")
    void sellFreesPlace() {
        GameState state = richStage();
        state.placeUnit(UnitType.SUPPORT, 0, 0);
        state.placeUnit(UnitType.SUPPORT, 1, 0);
        assertEquals(PlaceResult.LIMIT_REACHED, state.placeUnit(UnitType.SUPPORT, 2, 0));

        assertTrue(state.sellUnit(state.getUnitAt(0, 0)));
        assertEquals(1, state.getPlacedCount(UnitLine.SUPPORT));
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.SUPPORT, 2, 0));
    }

    @Test
    @DisplayName("A full line does not block the other lines")
    void linesAreIndependent() {
        GameState state = richStage();
        state.placeUnit(UnitType.SUPPORT, 0, 0);
        state.placeUnit(UnitType.SUPPORT, 1, 0);
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.ARCHER, 2, 0));
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.MAGE, 3, 0));
        assertEquals(1, state.getPlacedCount(UnitLine.ARCHER));
        assertEquals(0, state.getPlacedCount(UnitLine.SWORDSMAN));
    }

    @Test
    @DisplayName("The limit is checked before the tile: a road click on a full line says LIMIT_REACHED")
    void limitCheckedBeforeTile() {
        GameState state = richStage();
        state.placeUnit(UnitType.SUPPORT, 0, 0);
        state.placeUnit(UnitType.SUPPORT, 1, 0);
        assertEquals(PlaceResult.LIMIT_REACHED, state.placeUnit(UnitType.SUPPORT, 3, 4));
    }

    @Test
    @DisplayName("7 Swordsmen fit, the 8th is refused")
    void eighthSwordsmanRefused() {
        GameState state = richStage();
        for (int col = 0; col < 7; col++) {
            assertEquals(PlaceResult.OK, state.placeUnit(UnitType.SWORDSMAN, col, 1));
        }
        assertEquals(PlaceResult.LIMIT_REACHED, state.placeUnit(UnitType.SWORDSMAN, 7, 1));
    }

    @Test
    @DisplayName("A null line is rejected")
    void nullLine() {
        GameState state = new GameState();
        assertThrows(IllegalArgumentException.class, () -> state.getPlacedCount(null));
        assertThrows(IllegalArgumentException.class, () -> state.getUnitLimit(null));
    }
}
