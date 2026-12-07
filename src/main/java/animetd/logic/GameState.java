package animetd.logic;

import animetd.entity.Enemy;
import animetd.entity.Renderable;
import animetd.util.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The real state of one stage being played (skeleton for step 1).
 *
 * <p>Why it implements {@link GameStateView}: the GUI is written against that interface
 * and currently uses {@code FakeGameState}. Because this class implements the same
 * interface, the GUI can switch to it by changing one {@code new} expression, with no
 * change to the drawing code.</p>
 *
 * <p>For now the stage starts running with no money and nothing on the map. Later steps
 * add enemies, units, waves and money here.</p>
 */
public class GameState implements GameStateView {

    private final List<Enemy> enemies = new ArrayList<>();
    private GameStatus status = GameStatus.RUNNING;
    private int money;
    private int baseHp = Constants.MAX_BASE_HP;
    private int currentWave = 1;

    /**
     * Creates a stage that is running, with full base HP and no money.
     */
    public GameState() {
        // Fields above already hold the starting values.
    }

    /**
     * Advances the stage by {@code deltaSeconds}. Does nothing unless the stage is
     * {@link GameStatus#RUNNING}. In step 1 there is nothing to move yet.
     *
     * @param deltaSeconds seconds since the previous frame
     */
    @Override
    public void update(double deltaSeconds) {
        if (status != GameStatus.RUNNING || deltaSeconds <= 0) {
            return;
        }
        // Step 2 and 3 fill this in: spawn, move enemies, units attack, clean up.
    }

    @Override
    public GameStatus getStatus() {
        return status;
    }

    @Override
    public int getMoney() {
        return money;
    }

    @Override
    public int getBaseHp() {
        return baseHp;
    }

    @Override
    public int getMaxBaseHp() {
        return Constants.MAX_BASE_HP;
    }

    @Override
    public int getCurrentWave() {
        return currentWave;
    }

    @Override
    public int getTotalWaves() {
        return Constants.WAVES_PER_STAGE;
    }

    /**
     * Adds an enemy to the map. Used by waves (step 3) and by the boss's summon skill.
     *
     * @param enemy the enemy to add
     * @throws IllegalArgumentException if {@code enemy} is null
     */
    public void spawnEnemy(Enemy enemy) {
        if (enemy == null) {
            throw new IllegalArgumentException("enemy must not be null");
        }
        enemies.add(enemy);
    }

    /**
     * Returns the enemies on the map as a read-only copy. Units use this to find targets.
     *
     * @return an unmodifiable list, never {@code null}
     */
    public List<Enemy> getEnemies() {
        return Collections.unmodifiableList(new ArrayList<>(enemies));
    }

    /**
     * Gives the player money, for example from a kill or the support unit's skill.
     *
     * @param amount money to add, {@code 0} or greater
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    public void addMoney(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative: " + amount);
        }
        money += amount;
    }

    /**
     * Returns a read-only copy, so the GUI cannot add or remove objects by mistake.
     *
     * @return an unmodifiable list, never {@code null}
     */
    @Override
    public List<Renderable> getRenderables() {
        return Collections.unmodifiableList(new ArrayList<>(enemies));
    }
}
