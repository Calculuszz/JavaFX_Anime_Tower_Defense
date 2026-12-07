package animetd.logic;

import animetd.entity.Renderable;

import java.util.List;

/**
 * Read-only view of a running stage, used by the GUI to draw the HUD and the map.
 *
 * <p>The real {@code GameState} (logic side) and {@code FakeGameState} (screen side,
 * used before the real logic exists) both implement this interface, so the GUI can
 * switch between them without changing any drawing code. This is polymorphism
 * through an interface.</p>
 */
public interface GameStateView {

    /**
     * Advances the stage by the given time step. Does nothing unless the status is
     * {@link GameStatus#RUNNING}.
     *
     * @param deltaSeconds seconds since the previous frame, {@code 0} or greater
     */
    void update(double deltaSeconds);

    /**
     * Returns the current status of the stage.
     *
     * @return the status, never {@code null}
     */
    GameStatus getStatus();

    /**
     * Returns the money the player can spend on placing and upgrading units.
     *
     * @return current money, {@code 0} or greater
     */
    int getMoney();

    /**
     * Returns the remaining HP of the player's base.
     *
     * @return base HP between {@code 0} and {@link #getMaxBaseHp()}
     */
    int getBaseHp();

    /**
     * Returns the HP the base starts the stage with.
     *
     * @return maximum base HP, greater than {@code 0}
     */
    int getMaxBaseHp();

    /**
     * Returns the number of the wave being played, starting at {@code 1}.
     *
     * @return current wave number
     */
    int getCurrentWave();

    /**
     * Returns how many waves this stage has in total.
     *
     * @return total number of waves
     */
    int getTotalWaves();

    /**
     * Returns everything that should be drawn this frame (units, enemies, projectiles).
     *
     * @return an unmodifiable list, never {@code null}
     */
    List<Renderable> getRenderables();
}
