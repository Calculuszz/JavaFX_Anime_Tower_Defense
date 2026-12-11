package animetd.logic;

import animetd.data.SpawnGroup;
import animetd.data.StageData;
import animetd.data.WaveData;
import animetd.entity.BossEnemy;
import animetd.entity.Enemy;
import animetd.entity.EnemyType;
import animetd.entity.NormalEnemy;
import animetd.entity.SplitterEnemy;
import animetd.entity.TankEnemy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests that enemies get more HP in later waves of a normal stage (+7% per wave),
 * including the enemies that appear mid-wave: Splitter children and boss minions.
 */
class EnemyHpScalingTest {

    private static final double EPS = 1e-9;
    /** A road so long that nobody reaches the base during a test. */
    private static final double[][] ROAD = {{0, 0}, {100_000, 0}};

    @Test
    @DisplayName("The multiplier grows in a straight line: wave 1 = 1.00, wave 5 = 1.28, wave 10 = 1.63")
    void multiplierIsLinear() {
        assertEquals(1.00, WaveManager.hpMultiplierForWave(1), EPS);
        assertEquals(1.07, WaveManager.hpMultiplierForWave(2), EPS);
        assertEquals(1.28, WaveManager.hpMultiplierForWave(5), EPS);
        assertEquals(1.63, WaveManager.hpMultiplierForWave(10), EPS);
    }

    @Test
    @DisplayName("Wave 0 or below is rejected")
    void waveBelowOneThrows() {
        assertThrows(IllegalArgumentException.class, () -> WaveManager.hpMultiplierForWave(0));
        assertThrows(IllegalArgumentException.class, () -> WaveManager.hpMultiplierForWave(-3));
    }

    @Test
    @DisplayName("A NORMAL of wave 1 has 60 HP, the same NORMAL in wave 5 has 77 HP")
    void laterWavesSpawnTougherEnemies() {
        GameState state = stageOfWaves(5, EnemyType.NORMAL);
        assertEquals(NormalEnemy.HP, spawnNextWave(state).getMaxHp());   // wave 1: x1.00
        for (int wave = 2; wave <= 4; wave++) {
            spawnNextWave(state);
        }
        Enemy wave5 = spawnNextWave(state);
        assertEquals(5, state.getCurrentWave());
        assertEquals(77, wave5.getMaxHp());          // round(60 x 1.28) = 77
        assertEquals(77, wave5.getHp());             // starts at full HP
    }

    @Test
    @DisplayName("The multiplier of a 3-wave stage follows the wave counter")
    void getEnemyHpMultiplierFollowsWave() {
        GameState state = stageOfWaves(3, EnemyType.TANK);
        assertEquals(1.00, state.getEnemyHpMultiplier(), EPS);
        spawnNextWave(state);
        Enemy tank2 = spawnNextWave(state);
        assertEquals(1.07, state.getEnemyHpMultiplier(), EPS);
        assertEquals(Math.round(TankEnemy.HP * 1.07), tank2.getMaxHp());   // 268
    }

    @Test
    @DisplayName("Splitter children inherit 35% of the scaled parent HP")
    void splitterChildrenScaleToo() {
        GameState state = stageOf(EnemyType.NORMAL, EnemyType.NORMAL, EnemyType.SPLITTER);
        spawnNextWave(state);
        spawnNextWave(state);
        Enemy parent = spawnNextWave(state);                 // wave 3: x1.14
        assertEquals(114, parent.getMaxHp());                // round(100 x 1.14)
        parent.takeDamage(parent.getHp());
        state.update(0.01);                                  // dies and splits
        List<Enemy> children = new ArrayList<>(state.getEnemies());
        assertEquals(SplitterEnemy.CHILDREN_PER_SPLIT, children.size());
        assertEquals(40, children.get(0).getMaxHp());        // round(114 x 0.35), not 35
    }

    @Test
    @DisplayName("Boss minions get the HP multiplier of the current wave")
    void bossMinionsScale() {
        GameState state = stageOfWaves(5, EnemyType.NORMAL);
        for (int wave = 1; wave <= 5; wave++) {
            spawnNextWave(state);
        }
        state.getEnemies().forEach(e -> e.takeDamage(e.getHp()));
        state.update(0.01);                                  // clear the field

        BossEnemy boss = new BossEnemy(state.getPaths().get(0));
        boss.update(BossEnemy.SKILL_COOLDOWN);
        boss.useSkill(state);
        for (Enemy minion : state.getEnemies()) {
            assertEquals(77, minion.getMaxHp());             // wave 5: round(60 x 1.28)
        }
    }

    /** A stage of {@code waves} waves, each one enemy of {@code type}. */
    private static GameState stageOfWaves(int waves, EnemyType type) {
        EnemyType[] types = new EnemyType[waves];
        Arrays.fill(types, type);
        return stageOf(types);
    }

    /** A stage with one wave per type; each wave sends one enemy of that type. */
    private static GameState stageOf(EnemyType... types) {
        List<WaveData> list = new ArrayList<>();
        for (EnemyType type : types) {
            list.add(new WaveData(List.of(new SpawnGroup(type, 1, 1.0, 0))));
        }
        return new GameState(new StageData("test", 0, List.<double[][]>of(ROAD), list));
    }

    /**
     * Kills whatever is on the map, skips the break and returns the one enemy the next
     * wave sends.
     */
    private static Enemy spawnNextWave(GameState state) {
        state.getEnemies().forEach(e -> e.takeDamage(e.getHp()));
        state.update(0.01);                // remove the dead
        state.update(0.01);                // the empty map ends the wave: break starts
        state.startNextWave();
        state.update(0.01);                // the new wave sends its enemy
        List<Enemy> enemies = state.getEnemies();
        assertEquals(1, enemies.size(), "one new enemy expected on wave " + state.getCurrentWave());
        return enemies.get(0);
    }
}
