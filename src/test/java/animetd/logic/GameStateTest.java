package animetd.logic;

import animetd.entity.NormalEnemy;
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
}
