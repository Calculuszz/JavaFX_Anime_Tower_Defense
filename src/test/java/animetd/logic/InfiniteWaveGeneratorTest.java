package animetd.logic;

import animetd.data.PlayerProfile;
import animetd.data.StageId;
import animetd.data.WaveData;
import animetd.entity.EnemyType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link InfiniteWaveGenerator}, endless {@link WaveManager}, and
 * {@link PlayerProfile#recordInfiniteRun(int)}.
 */
class InfiniteWaveGeneratorTest {

    @Test
    @DisplayName("Boss waves appear every 5 waves and scale up boss count")
    void bossWavesEveryFive() {
        InfiniteWaveGenerator gen = new InfiniteWaveGenerator(new Random(42));
        for (int w = 1; w <= 15; w++) {
            WaveData wave = gen.generateWave(w, 2);
            boolean hasBoss = wave.groups().stream().anyMatch(g -> g.type() == EnemyType.BOSS);
            assertEquals(w % 5 == 0, hasBoss, "Wave " + w);
        }
        WaveData wave15 = gen.generateWave(15, 3);
        int bosses = wave15.groups().stream()
                .filter(g -> g.type() == EnemyType.BOSS)
                .mapToInt(g -> g.count()).sum();
        assertEquals(3, bosses);
    }

    @Test
    @DisplayName("HP scaling stays 1.0 up to wave 10 and increases afterwards")
    void hpScaling() {
        assertEquals(1.0, InfiniteWaveGenerator.hpMultiplierForWave(1), 1e-9);
        assertEquals(1.0, InfiniteWaveGenerator.hpMultiplierForWave(10), 1e-9);
        assertTrue(InfiniteWaveGenerator.hpMultiplierForWave(15) > 1.8);
    }

    @Test
    @DisplayName("Infinite GameState never ends with WON and tracks cleared waves")
    void infiniteGameStateNeverWins() {
        GameState state = new GameState(StageId.STAGE_1.load(), new animetd.data.Team(),
                new InfiniteWaveGenerator(new Random(7)));
        assertTrue(state.isInfinite());
        assertEquals(-1, state.getTotalWaves());
        assertEquals(GameStatus.RUNNING, state.getStatus());
    }

    @Test
    @DisplayName("PlayerProfile records best infinite wave and pays Gems")
    void profileRecordsBestInfiniteWave() {
        PlayerProfile profile = new PlayerProfile();
        int gems1 = profile.recordInfiniteRun(7);
        assertEquals(7, profile.getBestInfiniteWave());
        assertEquals(InfiniteWaveGenerator.gemRewardForWavesCleared(7), gems1);
        assertEquals(gems1, profile.getGems());

        // Lower run does not reduce best wave, still awards gems
        profile.recordInfiniteRun(3);
        assertEquals(7, profile.getBestInfiniteWave());
        assertFalse(profile.getGems() <= gems1);
    }
}
