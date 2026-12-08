package animetd.entity;

import animetd.data.StageData;
import animetd.data.StageLoader;
import animetd.logic.GameState;
import animetd.logic.GameStatus;
import animetd.logic.Path;
import animetd.util.Constants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link SplitterEnemy} splitting, generation limits, rewards, and GameState win timing.
 */
class SplitterEnemyTest {

    private final Path path = new Path(new double[][] {{0, 0}, {2000, 0}});

    @Test
    @DisplayName("Killing generation 0 inside GameState gives 2 children with HP 35, speed 100, reward 4, generation 1")
    void splitsGenerationZero() {
        GameState state = new GameState();
        SplitterEnemy parent = new SplitterEnemy(path);
        state.spawnEnemy(parent);

        parent.takeDamage(SplitterEnemy.BASE_HP);
        state.update(0.1);

        assertEquals(2, state.getEnemies().size());
        for (Enemy e : state.getEnemies()) {
            assertTrue(e instanceof SplitterEnemy);
            SplitterEnemy child = (SplitterEnemy) e;
            assertEquals(1, child.getGeneration());
            assertEquals(35, child.getMaxHp());
            assertEquals(100, child.getBaseSpeed());
            assertEquals(4, child.getReward());
        }
    }

    @Test
    @DisplayName("Killing a child gives 2 grandchildren with HP 12, reward 1; killing grandchildren adds nothing")
    void splitsUpToTwoGenerations() {
        GameState state = new GameState();
        SplitterEnemy parent = new SplitterEnemy(path);
        state.spawnEnemy(parent);

        parent.takeDamage(SplitterEnemy.BASE_HP);
        state.update(0.1);

        List<Enemy> children = new ArrayList<>(state.getEnemies());
        for (Enemy child : children) {
            child.takeDamage(child.getMaxHp());
        }
        state.update(0.1);

        assertEquals(4, state.getEnemies().size());
        for (Enemy e : state.getEnemies()) {
            SplitterEnemy grand = (SplitterEnemy) e;
            assertEquals(2, grand.getGeneration());
            assertEquals(12, grand.getMaxHp());
            assertEquals(1, grand.getReward());
        }

        List<Enemy> grandchildren = new ArrayList<>(state.getEnemies());
        for (Enemy grand : grandchildren) {
            grand.takeDamage(grand.getMaxHp());
        }
        state.update(0.1);
        assertTrue(state.getEnemies().isEmpty());
    }

    @Test
    @DisplayName("Full split chain yields 7 enemies total and +22 money")
    void fullChainRewardAndCount() {
        GameState state = new GameState();
        SplitterEnemy parent = new SplitterEnemy(path);
        state.spawnEnemy(parent);

        int killedCount = 0;
        parent.takeDamage(parent.getMaxHp());
        killedCount++;
        state.update(0.1);

        List<Enemy> gen1 = new ArrayList<>(state.getEnemies());
        for (Enemy e : gen1) {
            e.takeDamage(e.getMaxHp());
            killedCount++;
        }
        state.update(0.1);

        List<Enemy> gen2 = new ArrayList<>(state.getEnemies());
        for (Enemy e : gen2) {
            e.takeDamage(e.getMaxHp());
            killedCount++;
        }
        state.update(0.1);

        assertEquals(7, killedCount);
        assertEquals(22, state.getMoney());
    }

    @Test
    @DisplayName("Reaching the base does not split")
    void reachingBaseDoesNotSplit() {
        Path shortPath = new Path(new double[][] {{0, 0}, {10, 0}});
        GameState state = new GameState();
        SplitterEnemy parent = new SplitterEnemy(shortPath);
        state.spawnEnemy(parent);

        state.update(1.0);
        assertTrue(state.getEnemies().isEmpty());
        assertEquals(Constants.MAX_BASE_HP - SplitterEnemy.BASE_DAMAGE, state.getBaseHp());
    }

    @Test
    @DisplayName("Stage is not WON while split children are still alive")
    void stageNotWonWhileChildrenAlive() {
        StageData data = StageLoader.fromJson("""
                { "startMoney": 0, "path": [[0, 0], [2000, 0]],
                  "waves": [ { "groups": [ { "type": "NORMAL", "count": 1, "interval": 0 } ] } ] }
                """);
        GameState state = new GameState(data);
        state.startNextWave();
        state.update(0.1); // spawns 1 NORMAL

        // Replace with a SplitterEnemy by killing the normal and spawning a splitter before wave finishes
        Enemy normal = state.getEnemies().get(0);
        SplitterEnemy splitter = new SplitterEnemy(state.getPath());
        state.spawnEnemy(splitter);
        normal.takeDamage(normal.getMaxHp());
        state.update(0.1);

        // Now kill the splitter; children spawn in cleanUp before decideResult()
        splitter.takeDamage(splitter.getMaxHp());
        state.update(0.1);

        assertEquals(2, state.getEnemies().size());
        assertEquals(GameStatus.RUNNING, state.getStatus());

        // Kill both children -> 4 grandchildren spawn, still RUNNING
        for (Enemy child : new ArrayList<>(state.getEnemies())) {
            child.takeDamage(child.getMaxHp());
        }
        state.update(0.1);
        assertEquals(4, state.getEnemies().size());
        assertEquals(GameStatus.RUNNING, state.getStatus());

        // Kill all 4 grandchildren -> next frame WaveManager sees empty map -> WON
        for (Enemy grand : new ArrayList<>(state.getEnemies())) {
            grand.takeDamage(grand.getMaxHp());
        }
        state.update(0.1);
        state.update(0.1);
        assertEquals(GameStatus.WON, state.getStatus());
    }
}
