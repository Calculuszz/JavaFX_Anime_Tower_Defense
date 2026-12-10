package animetd.logic;

import animetd.entity.Archer;
import animetd.entity.NormalEnemy;
import animetd.entity.Swordsman;
import animetd.entity.Unit;
import animetd.entity.UnitPath;
import animetd.entity.UnitType;
import animetd.util.Constants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests what the player can do: place, sell, upgrade, pause, skip the break.
 * Uses the empty stage, whose road runs straight along row 4.
 */
class PlayerActionsTest {

    private GameState stageWithMoney(int money) {
        GameState state = new GameState();
        state.addMoney(money);
        return state;
    }

    @Test
    @DisplayName("Example from the plan: Archer on (5, 2) with 300 money")
    void placeArcher() {
        GameState state = stageWithMoney(300);
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.ARCHER, 5, 2));
        assertEquals(180, state.getMoney());
        Unit archer = state.getUnitAt(5, 2);
        assertInstanceOf(Archer.class, archer);
        assertEquals(352, archer.getX());
        assertEquals(160, archer.getY());
        assertEquals(1, state.getUnits().size());
        assertTrue(state.getRenderables().contains(archer));
        assertFalse(state.canPlace(5, 2));
    }

    @Test
    @DisplayName("Each failure has its own reason and never costs money")
    void placeFailures() {
        GameState state = stageWithMoney(150);
        assertEquals(PlaceResult.NOT_BUILDABLE, state.placeUnit(UnitType.SWORDSMAN, 3, 4));  // road
        assertEquals(PlaceResult.NOT_BUILDABLE, state.placeUnit(UnitType.SWORDSMAN, -1, 0));
        assertEquals(PlaceResult.NOT_BUILDABLE,
                state.placeUnit(UnitType.SWORDSMAN, Constants.MAP_COLS, 0));
        assertEquals(PlaceResult.NOT_ENOUGH_MONEY, state.placeUnit(UnitType.MAGE, 0, 0));
        assertEquals(150, state.getMoney());

        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.SWORDSMAN, 0, 0));
        assertEquals(PlaceResult.OCCUPIED, state.placeUnit(UnitType.SWORDSMAN, 0, 0));
        assertEquals(50, state.getMoney());
        assertThrows(IllegalArgumentException.class, () -> state.placeUnit(null, 1, 1));
    }

    @Test
    @DisplayName("Selling gives back half of everything spent and frees the tile")
    void sell() {
        GameState state = stageWithMoney(240);
        state.placeUnit(UnitType.ARCHER, 5, 2);           // 240 - 120 = 120
        Unit archer = state.getUnitAt(5, 2);
        assertTrue(state.upgradeUnit(archer));             // 120 - 120 = 0, spent 240
        assertEquals(0, state.getMoney());
        assertTrue(state.sellUnit(archer));                // + 240 / 2 = 120
        assertEquals(120, state.getMoney());
        assertNull(state.getUnitAt(5, 2));
        assertTrue(state.canPlace(5, 2));
        assertTrue(state.getUnits().isEmpty());
        assertFalse(state.sellUnit(archer));               // already sold
        assertFalse(state.sellUnit(new Swordsman(0, 0)));  // never placed
        assertFalse(state.sellUnit(null));
    }

    @Test
    @DisplayName("Upgrade costs 100, 150, 225, 338 for a Swordsman, then max level says no")
    void upgrade() {
        GameState state = stageWithMoney(100 + 100 + 150 + 225 + 338 + 50);  // buy + 4 upgrades + 50
        state.placeUnit(UnitType.SWORDSMAN, 0, 0);
        Unit sword = state.getUnitAt(0, 0);
        int[] costs = {100, 150, 225, 338};
        int money = state.getMoney();
        for (int cost : costs) {
            assertTrue(state.upgradeUnit(sword));
            money -= cost;
            assertEquals(money, state.getMoney());
        }
        assertEquals(50, state.getMoney());
        assertEquals(Unit.MAX_LEVEL, sword.getLevel());
        assertFalse(state.upgradeUnit(sword));
        assertEquals(50, state.getMoney());
    }

    @Test
    @DisplayName("Choosing a path is free, needs max stars and works only once")
    void choosePath() {
        GameState state = stageWithMoney(100 + 100 + 150 + 225 + 338);
        state.placeUnit(UnitType.SWORDSMAN, 0, 0);
        Unit sword = state.getUnitAt(0, 0);
        assertFalse(state.choosePath(sword, UnitPath.POWER));     // still 1 star
        while (state.upgradeUnit(sword)) {
            // upgrade to max stars, money runs out exactly
        }
        assertEquals(0, state.getMoney());
        assertTrue(state.choosePath(sword, UnitPath.POWER));      // free with 0 money
        assertEquals(UnitPath.POWER, sword.getPath());
        assertEquals(0, state.getMoney());
        assertFalse(state.choosePath(sword, UnitPath.RANGE));     // only once
        assertFalse(state.choosePath(sword, null));
        assertFalse(state.choosePath(new Swordsman(0, 0), UnitPath.POWER));   // not placed
    }

    @Test
    @DisplayName("Upgrade without enough money does nothing")
    void upgradeTooPoor() {
        GameState state = stageWithMoney(150);
        state.placeUnit(UnitType.SWORDSMAN, 0, 0);         // 50 left, upgrade costs 100
        Unit sword = state.getUnitAt(0, 0);
        assertFalse(state.upgradeUnit(sword));
        assertEquals(1, sword.getLevel());
        assertEquals(50, state.getMoney());
        assertFalse(state.upgradeUnit(new Swordsman(0, 0)));
    }

    @Test
    @DisplayName("While paused nothing moves; resume continues")
    void pauseAndResume() {
        GameState state = new GameState();
        NormalEnemy enemy = new NormalEnemy(state.getPath());
        state.spawnEnemy(enemy);
        state.pause();
        assertEquals(GameStatus.PAUSED, state.getStatus());
        state.update(1);
        assertEquals(0, enemy.getDistanceTravelled());
        state.resume();
        assertEquals(GameStatus.RUNNING, state.getStatus());
        state.update(1);
        assertEquals(NormalEnemy.SPEED, enemy.getDistanceTravelled(), 1e-9);
    }

    @Test
    @DisplayName("Placed units really fight: a Swordsman kills an enemy walking past")
    void unitsFight() {
        GameState state = stageWithMoney(100);
        state.placeUnit(UnitType.SWORDSMAN, 2, 3);          // next to the road on row 4
        NormalEnemy enemy = new NormalEnemy(state.getPath());
        state.spawnEnemy(enemy);
        for (int i = 0; i < 100 && !enemy.isDead(); i++) {
            state.update(0.1);
        }
        assertTrue(enemy.isDead());
        state.update(0.1);
        assertEquals(NormalEnemy.REWARD, state.getMoney());
    }

    @Test
    @DisplayName("Archers' arrows are collected by the loop and fly to the target")
    void arrowsInLoop() {
        GameState state = stageWithMoney(120);
        state.placeUnit(UnitType.ARCHER, 2, 3);
        state.spawnEnemy(new NormalEnemy(state.getPath()));
        state.update(0.1);
        assertEquals(1, state.getProjectiles().size());
        for (int i = 0; i < 20; i++) {
            state.update(0.1);
        }
        assertTrue(state.getEnemies().isEmpty() || state.getEnemies().get(0).getHp() < NormalEnemy.HP);
    }

    @Test
    @DisplayName("startNextWave skips the break, and a won stage cannot be resumed")
    void skipBreakAndGameOver() {
        GameState state = new GameState(animetd.data.StageLoader.fromJson("""
                { "startMoney": 0, "path": [[0, 32], [100, 32]],
                  "waves": [ { "groups": [ { "type": "NORMAL", "count": 1, "interval": 0 } ] } ] }
                """));
        assertEquals(WaveManager.BREAK_SECONDS, state.getBreakTimeLeft());
        state.startNextWave();
        state.update(0.01);
        assertEquals(1, state.getEnemies().size());
        assertEquals(0, state.getBreakTimeLeft());
        state.getEnemies().get(0).takeDamage(NormalEnemy.HP);
        state.update(0.01);
        state.update(0.01);
        assertEquals(GameStatus.WON, state.getStatus());
        state.pause();
        state.resume();
        assertEquals(GameStatus.WON, state.getStatus());
    }

    @Test
    @DisplayName("getUnitAt returns the same unit object that was placed")
    void sameUnit() {
        GameState state = stageWithMoney(100);
        state.placeUnit(UnitType.SWORDSMAN, 7, 7);
        assertSame(state.getUnits().get(0), state.getUnitAt(7, 7));
    }
}
