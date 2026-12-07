package animetd.logic;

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
    @DisplayName("A new stage starts RUNNING with full base HP, no money and wave 1")
    void startsRunning() {
        GameStateView state = new GameState();
        assertEquals(GameStatus.RUNNING, state.getStatus());
        assertEquals(0, state.getMoney());
        assertEquals(Constants.MAX_BASE_HP, state.getBaseHp());
        assertEquals(Constants.MAX_BASE_HP, state.getMaxBaseHp());
        assertEquals(1, state.getCurrentWave());
        assertEquals(Constants.WAVES_PER_STAGE, state.getTotalWaves());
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
}
