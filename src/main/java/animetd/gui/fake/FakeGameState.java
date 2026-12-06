package animetd.gui.fake;

import animetd.entity.Renderable;
import animetd.logic.GameStateView;
import animetd.logic.GameStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Simulated game data for building screens before the real {@code GameState} exists.
 *
 * <p>It spawns enemies on a fixed path, removes them when they reach the base and
 * lowers the base HP, so the HUD and the map have moving data to show. Once the real
 * logic is merged the GUI swaps this class for {@code GameState}, since both implement
 * {@link GameStateView}.</p>
 */
public class FakeGameState implements GameStateView {

    /** HP the fake base starts with. */
    public static final int MAX_BASE_HP = 20;

    /** Money the fake player starts with. */
    public static final int START_MONEY = 500;

    /** Number of waves the fake stage reports. */
    public static final int TOTAL_WAVES = 10;

    /** Default enemy speed in pixels per second. */
    public static final double ENEMY_SPEED = 80;

    /** Sprite key every fake enemy reports. */
    public static final String ENEMY_SPRITE_KEY = "test_sprite";

    private static final double[][] DEFAULT_WAYPOINTS = {
        {0, 360}, {320, 360}, {320, 160}, {800, 160}, {800, 560}, {1280, 560}
    };

    private final FakePath path;
    private final List<FakeEnemy> enemies = new ArrayList<>();
    private GameStatus status = GameStatus.RUNNING;
    private final int money = START_MONEY;
    private int baseHp = MAX_BASE_HP;
    private final int currentWave = 1;

    /**
     * Creates a fake stage with the given number of enemies spread along the default path.
     *
     * @param enemyCount how many enemies to spawn, {@code 0} or greater
     * @throws IllegalArgumentException if {@code enemyCount} is negative
     */
    public FakeGameState(int enemyCount) {
        if (enemyCount < 0) {
            throw new IllegalArgumentException("enemyCount must not be negative: " + enemyCount);
        }
        this.path = new FakePath(DEFAULT_WAYPOINTS);
        double spacing = enemyCount == 0 ? 0 : path.getLength() / enemyCount;
        for (int i = 0; i < enemyCount; i++) {
            // Spread enemies evenly along the path so the map is full from the first frame.
            enemies.add(new FakeEnemy(path, ENEMY_SPEED, ENEMY_SPRITE_KEY, i * spacing));
        }
    }

    @Override
    public void update(double deltaSeconds) {
        if (status != GameStatus.RUNNING || deltaSeconds <= 0) {
            return;
        }
        for (FakeEnemy enemy : enemies) {
            enemy.update(deltaSeconds);
        }
        int reached = 0;
        for (FakeEnemy enemy : enemies) {
            if (enemy.hasReachedEnd()) {
                reached++;
            }
        }
        enemies.removeIf(FakeEnemy::hasReachedEnd);
        baseHp = Math.max(0, baseHp - reached);
        if (baseHp == 0) {
            status = GameStatus.LOST;
        } else if (enemies.isEmpty()) {
            status = GameStatus.WON;
        }
    }

    /**
     * Pauses or resumes the fake stage. Has no effect after the stage is won or lost.
     *
     * @param paused {@code true} to pause, {@code false} to resume
     */
    public void setPaused(boolean paused) {
        if (status == GameStatus.RUNNING || status == GameStatus.PAUSED) {
            status = paused ? GameStatus.PAUSED : GameStatus.RUNNING;
        }
    }

    /**
     * Returns the path the fake enemies walk along, so the GUI can draw it.
     *
     * @return the path
     */
    public FakePath getPath() {
        return path;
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
        return MAX_BASE_HP;
    }

    @Override
    public int getCurrentWave() {
        return currentWave;
    }

    @Override
    public int getTotalWaves() {
        return TOTAL_WAVES;
    }

    @Override
    public List<Renderable> getRenderables() {
        return Collections.unmodifiableList(new ArrayList<>(enemies));
    }
}
