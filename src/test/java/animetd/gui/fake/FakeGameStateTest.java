package animetd.gui.fake;

import animetd.entity.Renderable;
import animetd.logic.GameStateView;
import animetd.logic.GameStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link FakeGameState}. The screens are built against this fake, so it must
 * behave like a real stage: enemies move, hurt the base, and the stage ends.
 */
class FakeGameStateTest {

    @Test
    @DisplayName("A new fake stage starts running with full HP and the requested enemies")
    void startsWithDefaults() {
        GameStateView state = new FakeGameState(50);
        assertEquals(GameStatus.RUNNING, state.getStatus());
        assertEquals(FakeGameState.MAX_BASE_HP, state.getBaseHp());
        assertEquals(FakeGameState.START_MONEY, state.getMoney());
        assertEquals(50, state.getRenderables().size());
        assertEquals(1, state.getCurrentWave());
    }

    @Test
    @DisplayName("Updating moves enemies along the path")
    void updateMovesEnemies() {
        FakeGameState state = new FakeGameState(1);
        Renderable enemy = state.getRenderables().get(0);
        double startX = enemy.getX();
        state.update(1.0);
        assertNotEquals(startX, enemy.getX());
    }

    @Test
    @DisplayName("Enemies that reach the base are removed and cost one base HP each")
    void enemiesReachingBaseCostHp() {
        FakeGameState state = new FakeGameState(5);
        double timeToCrossMap = state.getPath().getLength() / FakeGameState.ENEMY_SPEED;
        state.update(timeToCrossMap + 1);
        assertEquals(0, state.getRenderables().size());
        assertEquals(FakeGameState.MAX_BASE_HP - 5, state.getBaseHp());
        assertEquals(GameStatus.WON, state.getStatus());
    }

    @Test
    @DisplayName("The stage is lost when more enemies get through than the base has HP")
    void baseHpReachesZero() {
        FakeGameState state = new FakeGameState(FakeGameState.MAX_BASE_HP + 5);
        state.update(state.getPath().getLength() / FakeGameState.ENEMY_SPEED + 1);
        assertEquals(0, state.getBaseHp());
        assertEquals(GameStatus.LOST, state.getStatus());
    }

    @Test
    @DisplayName("Nothing moves while paused, and resuming continues the stage")
    void pauseStopsTime() {
        FakeGameState state = new FakeGameState(1);
        Renderable enemy = state.getRenderables().get(0);
        state.setPaused(true);
        double x = enemy.getX();
        state.update(1.0);
        assertEquals(GameStatus.PAUSED, state.getStatus());
        assertEquals(x, enemy.getX());
        state.setPaused(false);
        state.update(1.0);
        assertNotEquals(x, enemy.getX());
    }

    @Test
    @DisplayName("The renderable list cannot be modified by the GUI")
    void renderablesAreReadOnly() {
        FakeGameState state = new FakeGameState(2);
        assertThrows(UnsupportedOperationException.class, () -> state.getRenderables().clear());
        assertEquals(2, state.getRenderables().size());
    }

    @Test
    @DisplayName("Animation frames stay within the frame count")
    void animationFrameInRange() {
        FakeGameState state = new FakeGameState(1);
        for (int i = 0; i < 20; i++) {
            state.update(0.07);
            int frame = state.getRenderables().get(0).getAnimationFrame();
            assertTrue(frame >= 0 && frame < FakeEnemy.FRAME_COUNT);
        }
    }

    @Test
    @DisplayName("A negative enemy count is rejected")
    void rejectsNegativeCount() {
        assertThrows(IllegalArgumentException.class, () -> new FakeGameState(-1));
    }
}
