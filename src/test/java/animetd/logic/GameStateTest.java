package animetd.logic;

import animetd.entity.NormalEnemy;
import animetd.entity.Swordsman;
import animetd.entity.TargetMode;
import animetd.entity.Unit;
import animetd.entity.UnitType;
import animetd.util.Constants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the step 1 skeleton of {@link GameState}. The GUI will swap
 * {@code FakeGameState} for this class, so it must report sensible starting values.
 */
class GameStateTest {

    @Test
    @DisplayName("The empty stage starts RUNNING with full base HP, no money, wave 1 of 0")
    void startsRunning() {
        GameStateView state = new GameState();
        assertEquals(GameStatus.RUNNING, state.getStatus());
        assertEquals(0, state.getMoney());
        assertEquals(Constants.MAX_BASE_HP, state.getBaseHp());
        assertEquals(Constants.MAX_BASE_HP, state.getMaxBaseHp());
        assertEquals(1, state.getCurrentWave());
        assertEquals(0, state.getTotalWaves());   // new GameState() is the empty stage (step 3)
    }

    @Test
    @DisplayName("A new stage has nothing to draw, and the list is read-only")
    void renderablesEmptyAndReadOnly() {
        GameState state = new GameState();
        assertTrue(state.getRenderables().isEmpty());
        assertThrows(UnsupportedOperationException.class,
                () -> state.getRenderables().add(null));
    }

    @Test
    @DisplayName("Updating an empty stage keeps it running")
    void updateKeepsRunning() {
        GameState state = new GameState();
        state.update(1.0);
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }

    @Test
    @DisplayName("Spawned enemies appear in getEnemies and in the renderables")
    void spawnEnemy() {
        GameState state = new GameState();
        Path path = new Path(new double[][] {{0, 0}, {100, 0}});
        state.spawnEnemy(new NormalEnemy(path));
        assertEquals(1, state.getEnemies().size());
        assertEquals(1, state.getRenderables().size());
        assertThrows(IllegalArgumentException.class, () -> state.spawnEnemy(null));
        assertThrows(UnsupportedOperationException.class, () -> state.getEnemies().clear());
    }

    @Test
    @DisplayName("addMoney adds money and rejects negative amounts")
    void addMoney() {
        GameState state = new GameState();
        state.addMoney(50);
        state.addMoney(25);
        assertEquals(75, state.getMoney());
        assertThrows(IllegalArgumentException.class, () -> state.addMoney(-1));
    }

    @Test
    @DisplayName("cycleTargetMode cycles FIRST -> STRONGEST -> CLOSEST -> FIRST; null or foreign unit throws")
    void cycleTargetMode() {
        GameState state = new GameState();
        state.addMoney(200);
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.SWORDSMAN, 0, 0));
        Unit unit = state.getUnitAt(0, 0);

        assertEquals(TargetMode.FIRST, unit.getTargetMode());
        assertEquals(TargetMode.STRONGEST, state.cycleTargetMode(unit));
        assertEquals(TargetMode.CLOSEST, state.cycleTargetMode(unit));
        assertEquals(TargetMode.FIRST, state.cycleTargetMode(unit));

        assertThrows(IllegalArgumentException.class, () -> state.cycleTargetMode(null));
        Unit foreign = new Swordsman(0, 0);
        assertThrows(IllegalArgumentException.class, () -> state.cycleTargetMode(foreign));
    }

    @Test
    @DisplayName("toggleSpeed switches 1.0 <-> 2.0 and doubles enemy movement per frame")
    void toggleSpeed() {
        GameState normal = new GameState();
        NormalEnemy e1 = new NormalEnemy(normal.getPath());
        normal.spawnEnemy(e1);
        normal.update(0.5);
        normal.update(0.5);

        GameState fast = new GameState();
        assertEquals(1.0, fast.getSpeed());
        fast.toggleSpeed();
        assertEquals(2.0, fast.getSpeed());
        NormalEnemy e2 = new NormalEnemy(fast.getPath());
        fast.spawnEnemy(e2);
        fast.update(0.5);

        assertEquals(e1.getDistanceTravelled(), e2.getDistanceTravelled(), 1e-9);

        fast.toggleSpeed();
        assertEquals(1.0, fast.getSpeed());
    }
}
