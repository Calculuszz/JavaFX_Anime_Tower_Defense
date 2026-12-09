package animetd.logic;

import animetd.data.SpawnGroup;
import animetd.data.WaveData;
import animetd.entity.EnemyType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Generates endless, progressively harder waves for Infinite Mode.
 *
 * <p>Pure logic class with no JavaFX dependency. Accepts a {@link RandomGenerator} so
 * JUnit tests can verify deterministic wave scaling and boss intervals.</p>
 */
public class InfiniteWaveGenerator {

    /** Boss waves occur every {@value #BOSS_WAVE_INTERVAL} waves (5, 10, 15, ...). */
    public static final int BOSS_WAVE_INTERVAL = 5;

    /** Gems awarded per cleared wave in Infinite Mode. */
    public static final int GEMS_PER_WAVE = 10;

    /** Extra bonus gems awarded for every boss milestone cleared (every 5 waves). */
    public static final int BOSS_MILESTONE_BONUS_GEMS = 25;

    private final RandomGenerator random;

    /**
     * Creates an infinite wave generator with a default random source.
     */
    public InfiniteWaveGenerator() {
        this(new Random());
    }

    /**
     * Creates an infinite wave generator with a seeded random source for deterministic tests.
     *
     * @param random source of randomness
     * @throws IllegalArgumentException if {@code random} is null
     */
    public InfiniteWaveGenerator(RandomGenerator random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.random = random;
    }

    /**
     * Builds the {@link WaveData} for the given 1-based wave number and number of roads.
     *
     * @param waveNumber 1-based wave number ({@code >= 1})
     * @param roadCount  number of roads on the chosen map ({@code >= 1})
     * @return generated wave data
     * @throws IllegalArgumentException if {@code waveNumber < 1} or {@code roadCount < 1}
     */
    public WaveData generateWave(int waveNumber, int roadCount) {
        if (waveNumber < 1 || roadCount < 1) {
            throw new IllegalArgumentException("waveNumber and roadCount must be >= 1");
        }
        List<SpawnGroup> groups = new ArrayList<>();
        double interval = Math.max(0.35, 1.35 - waveNumber * 0.045);

        // Core frontline group
        int baseCount = 5 + waveNumber * 2;
        EnemyType primary = waveNumber < 3 ? EnemyType.NORMAL
                : (waveNumber % 3 == 0 ? EnemyType.TANK : EnemyType.NORMAL);
        int primaryCount = primary == EnemyType.TANK ? Math.max(2, baseCount / 3) : baseCount;
        groups.add(new SpawnGroup(primary, primaryCount, interval, 0.0, pickRoad(roadCount)));

        // Secondary flanking group from wave 2+
        if (waveNumber >= 2) {
            EnemyType flank = pickFlankType(waveNumber);
            int flankCount = Math.max(2, 2 + waveNumber);
            groups.add(new SpawnGroup(flank, flankCount, Math.max(0.4, interval * 0.9),
                    2.5, pickRoad(roadCount)));
        }

        // Specialist group (Healer / Shield / Splitter) from wave 4+
        if (waveNumber >= 4) {
            EnemyType special = switch (waveNumber % 3) {
                case 0 -> EnemyType.HEALER;
                case 1 -> EnemyType.SHIELD;
                default -> EnemyType.SPLITTER;
            };
            int specCount = special == EnemyType.HEALER
                    ? Math.min(4, 1 + waveNumber / 5)
                    : Math.max(2, 1 + waveNumber / 3);
            groups.add(new SpawnGroup(special, specCount, 1.6, 4.5, pickRoad(roadCount)));
        }

        // Boss wave every 5 waves!
        if (isBossWave(waveNumber)) {
            int bossCount = Math.max(1, waveNumber / BOSS_WAVE_INTERVAL);
            groups.add(new SpawnGroup(EnemyType.BOSS, bossCount, 4.0, 5.0, pickRoad(roadCount)));
        }

        return new WaveData(groups);
    }

    /**
     * Returns whether the given wave number is a Boss Wave (5, 10, 15, ...).
     *
     * @param waveNumber 1-based wave number
     * @return {@code true} on multiples of {@value #BOSS_WAVE_INTERVAL}
     */
    public static boolean isBossWave(int waveNumber) {
        return waveNumber > 0 && waveNumber % BOSS_WAVE_INTERVAL == 0;
    }

    /**
     * Returns the HP scaling multiplier for enemies spawned on {@code waveNumber}.
     * Waves 1 to 10 use {@code 1.0}; deeper waves increase by +18% per wave.
     *
     * @param waveNumber 1-based wave number
     * @return HP multiplier ({@code >= 1.0})
     */
    public static double hpMultiplierForWave(int waveNumber) {
        if (waveNumber <= 10) {
            return 1.0;
        }
        return 1.0 + (waveNumber - 10) * 0.18;
    }

    /**
     * Calculates the Gem reward for clearing {@code wavesCleared} waves in Infinite Mode.
     *
     * @param wavesCleared number of completed waves ({@code >= 0})
     * @return gems earned
     */
    public static int gemRewardForWavesCleared(int wavesCleared) {
        if (wavesCleared <= 0) {
            return 0;
        }
        return wavesCleared * GEMS_PER_WAVE + (wavesCleared / BOSS_WAVE_INTERVAL) * BOSS_MILESTONE_BONUS_GEMS;
    }

    private EnemyType pickFlankType(int waveNumber) {
        List<EnemyType> pool = new ArrayList<>();
        pool.add(EnemyType.FAST);
        if (waveNumber >= 3) {
            pool.add(EnemyType.FLYING);
        }
        if (waveNumber >= 5) {
            pool.add(EnemyType.SHIELD);
        }
        return pool.get(random.nextInt(pool.size()));
    }

    private int pickRoad(int roadCount) {
        return roadCount == 1 ? 0 : random.nextInt(roadCount);
    }
}
