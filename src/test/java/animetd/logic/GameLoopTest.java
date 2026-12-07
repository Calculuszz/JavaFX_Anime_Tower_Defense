package animetd.logic;

import animetd.data.StageData;
import animetd.data.StageLoader;
import animetd.entity.BossEnemy;
import animetd.entity.Enemy;
import animetd.entity.NormalEnemy;
import animetd.entity.TankEnemy;
import animetd.util.Constants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the six steps of {@link GameState#update(double)} with enemies only.
 * Units are placed in the step 3.4 tests.
 */
class GameLoopTest {

    /** A 100 px road: a NORMAL enemy (70 px/s) walks it in about 1.4 s. */
    private static StageData shortStage(String groups) {
        return StageLoader.fromJson("""
                { "startMoney": 0, "path": [[0, 32], [100, 32]],
                  "waves": [ { "groups": [ %s ] } ] }
                """.formatted(groups));
    }

    private static void play(GameState state, double seconds) {
        for (double t = 0; t < seconds; t += 0.1) {
            state.update(0.1);
        }
    }

    @Test
    @DisplayName("An enemy that reaches the base costs its base damage and gives no money")
    void reachingBase() {
        GameState state = new GameState();
        Enemy tank = new TankEnemy(state.getPath());
        state.spawnEnemy(tank);
        play(state, state.getPath().getLength() / TankEnemy.SPEED + 1);
        assertEquals(Constants.MAX_BASE_HP - TankEnemy.BASE_DAMAGE, state.getBaseHp());
        assertTrue(state.getEnemies().isEmpty());
        assertEquals(0, state.getMoney());
    }

    @Test
    @DisplayName("A dead enemy pays its reward exactly once and is removed")
    void killReward() {
        GameState state = new GameState();
        Enemy enemy = new NormalEnemy(state.getPath());
        state.spawnEnemy(enemy);
        enemy.takeDamage(NormalEnemy.HP);
        state.update(0.1);
        state.update(0.1);
        assertEquals(NormalEnemy.REWARD, state.getMoney());
        assertTrue(state.getEnemies().isEmpty());
        assertTrue(state.getRenderables().isEmpty());
    }

    @Test
    @DisplayName("Base HP 0 means LOST, and after that update changes nothing")
    void lost() {
        GameState state = new GameState(shortStage(
                "{ \"type\": \"NORMAL\", \"count\": 30, \"interval\": 0.2 }"));
        state.update(WaveManager.BREAK_SECONDS);
        play(state, 20);
        assertEquals(GameStatus.LOST, state.getStatus());
        assertEquals(0, state.getBaseHp());
        int enemiesLeft = state.getEnemies().size();
        play(state, 5);
        assertEquals(enemiesLeft, state.getEnemies().size());
    }

    @Test
    @DisplayName("Lost is checked before won: the last enemies take the last HP")
    void lostBeatsWon() {
        GameState state = new GameState(shortStage(
                "{ \"type\": \"BOSS\", \"count\": 4, \"interval\": 0 }"));   // 4 x 5 = 20 HP
        state.update(WaveManager.BREAK_SECONDS);
        play(state, 5);
        assertEquals(GameStatus.LOST, state.getStatus());
    }

    @Test
    @DisplayName("Clearing every wave means WON")
    void won() {
        GameState state = new GameState(shortStage(
                "{ \"type\": \"NORMAL\", \"count\": 1, \"interval\": 0 }"));
        state.update(WaveManager.BREAK_SECONDS - 0.05);    // almost the end of the break
        state.update(0.1);                                  // break over, the enemy appears
        assertEquals(1, state.getEnemies().size());
        state.getEnemies().get(0).takeDamage(NormalEnemy.HP);
        state.update(0.1);                                  // cleaned up, map empty
        state.update(0.1);                                  // wave manager sees the empty map
        assertEquals(GameStatus.WON, state.getStatus());
        assertEquals(NormalEnemy.REWARD, state.getMoney());
    }

    @Test
    @DisplayName("The empty stage never wins by itself")
    void emptyStageNeverWins() {
        GameState state = new GameState();
        play(state, 30);
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }

    @Test
    @DisplayName("The boss summons during the loop without crashing; minions join the map")
    void bossSummonsInLoop() {
        GameState state = new GameState();
        state.spawnEnemy(new BossEnemy(state.getPath()));
        play(state, BossEnemy.SKILL_COOLDOWN + 0.2);
        assertEquals(1 + BossEnemy.MINIONS_PER_SUMMON, state.getEnemies().size());
    }

    @Test
    @DisplayName("stage1.json: the first enemies come after the 10 s break")
    void stageOneFirstWave() {
        GameState state = new GameState(StageLoader.load("/data/stage1.json"));
        assertEquals(300, state.getMoney());
        assertEquals(10, state.getTotalWaves());
        play(state, 9.5);
        assertTrue(state.getEnemies().isEmpty());
        play(state, 1);
        assertEquals(1, state.getEnemies().size());
        assertEquals(1, state.getCurrentWave());
    }
}
