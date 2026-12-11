package animetd.logic;

import animetd.data.SpawnGroup;
import animetd.data.WaveData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The timetable of a stage: says which enemies to send and when.
 *
 * <p>When a wave starts, its groups are turned into one list of "at second t, send type
 * X", sorted by time. Each frame every entry whose time has come is sent.</p>
 * <pre>
 * wave 2: NORMAL x6 every 1.2 s, FAST x3 every 1.0 s after 8 s
 *   0.0 N | 1.2 N | 2.4 N | 3.6 N | 4.8 N | 6.0 N | 8.0 F | 9.0 F | 10.0 F
 * </pre>
 *
 * <p>A wave ends when everything is sent <b>and</b> the map is empty. Then there is a
 * break of {@value #BREAK_SECONDS} seconds (also before wave 1, so the player can place
 * units). {@link #startNextWave()} skips the rest of a break.</p>
 *
 * <p>Why it returns {@link SpawnRequest}s instead of spawning: it does not need to know
 * {@code GameState} or the roads, so it can be tested alone with plain numbers.</p>
 */
public class WaveManager {

    /** Seconds of break before each wave. */
    public static final double BREAK_SECONDS = 10.0;

    /**
     * Extra enemy HP per wave in a normal stage: {@code 0.07} means +7% of the base HP
     * for every wave after the first.
     */
    public static final double HP_GROWTH_PER_WAVE = 0.07;

    /** One entry of the timetable: at {@code time} seconds into the wave, send {@code request}. */
    private record ScheduledSpawn(double time, SpawnRequest request) {
    }

    private final List<WaveData> waves;
    private final InfiniteWaveGenerator infiniteGenerator;
    private final int roadCount;
    private final List<ScheduledSpawn> schedule = new ArrayList<>();
    private int waveIndex;
    private double clock;
    private boolean inBreak = true;
    private double breakTimer = BREAK_SECONDS;
    private boolean finished;

    /**
     * Creates the timetable for a list of waves. An empty list means a stage with no
     * waves, which is finished from the start.
     *
     * @param waves the waves in order, as checked by {@code StageLoader}
     * @throws IllegalArgumentException if {@code waves} is null
     */
    public WaveManager(List<WaveData> waves) {
        if (waves == null) {
            throw new IllegalArgumentException("waves must not be null");
        }
        this.waves = List.copyOf(waves);
        this.infiniteGenerator = null;
        this.roadCount = 1;
        this.finished = this.waves.isEmpty();
    }

    /**
     * Creates an endless timetable backed by an {@link InfiniteWaveGenerator}.
     *
     * @param generator generates each wave on demand
     * @param roadCount number of roads on the map ({@code >= 1})
     * @throws IllegalArgumentException if {@code generator} is null or {@code roadCount < 1}
     */
    public WaveManager(InfiniteWaveGenerator generator, int roadCount) {
        if (generator == null || roadCount < 1) {
            throw new IllegalArgumentException("generator must not be null and roadCount >= 1");
        }
        this.waves = List.of();
        this.infiniteGenerator = generator;
        this.roadCount = roadCount;
        this.finished = false;
    }

    /**
     * Moves the timetable forward and returns the enemies to send in this frame.
     *
     * @param deltaSeconds seconds since the previous frame
     * @param fieldEmpty   {@code true} if no enemy is on the map now; a wave only ends
     *                     when its enemies are all gone
     * @return enemies to spawn now (type and road), in order; empty if none
     */
    public List<SpawnRequest> update(double deltaSeconds, boolean fieldEmpty) {
        List<SpawnRequest> toSpawn = new ArrayList<>();
        if (finished || deltaSeconds <= 0) {
            return toSpawn;
        }
        if (inBreak) {
            breakTimer -= deltaSeconds;
            if (breakTimer > 0) {
                return toSpawn;
            }
            startWave(-breakTimer);   // time left over after the break counts for the wave
        } else {
            clock += deltaSeconds;
        }
        // The list is sorted by time, so the entries that are due are always at the front.
        while (!schedule.isEmpty() && schedule.get(0).time() <= clock) {
            toSpawn.add(schedule.remove(0).request());
        }
        if (schedule.isEmpty() && fieldEmpty && toSpawn.isEmpty()) {
            endWave();
        }
        return toSpawn;
    }

    private void startWave(double startClock) {
        inBreak = false;
        breakTimer = 0;
        clock = startClock;
        WaveData data = infiniteGenerator != null
                ? infiniteGenerator.generateWave(waveIndex + 1, roadCount)
                : waves.get(waveIndex);
        for (SpawnGroup group : data.groups()) {
            for (int i = 0; i < group.count(); i++) {
                schedule.add(new ScheduledSpawn(group.delay() + i * group.interval(),
                        new SpawnRequest(group.type(), group.path())));
            }
        }
        // Stable sort: entries with the same time keep the order of the JSON file.
        schedule.sort(Comparator.comparingDouble(ScheduledSpawn::time));
    }

    private void endWave() {
        if (infiniteGenerator != null) {
            waveIndex++;
            inBreak = true;
            breakTimer = BREAK_SECONDS;
        } else if (waveIndex == waves.size() - 1) {
            finished = true;
        } else {
            waveIndex++;
            inBreak = true;
            breakTimer = BREAK_SECONDS;
        }
    }

    /**
     * Skips the rest of the current break, so the next wave starts on the next update.
     * Does nothing while a wave is running.
     */
    public void startNextWave() {
        if (inBreak && !finished) {
            breakTimer = 0;
        }
    }

    /**
     * Returns the wave being played, or the next one during a break, counted from 1.
     * The GUI shows it as "Wave 3/10".
     *
     * @return the wave number, from {@code 1} to {@link #getTotalWaves()}
     */
    public int getCurrentWave() {
        return waveIndex + 1;
    }

    /**
     * Returns the HP multiplier for enemies of a normal (non-infinite) stage.
     * It grows in a straight line: {@code 1 + (wave - 1) * HP_GROWTH_PER_WAVE}.
     *
     * <pre>
     * wave        1     2     5     10
     * multiplier  1.00  1.07  1.28  1.63
     * NORMAL HP   60    64    77    98
     * </pre>
     *
     * @param waveNumber the wave, counted from 1
     * @return the multiplier, {@code 1.0} on wave 1 and bigger after
     * @throws IllegalArgumentException if {@code waveNumber < 1}
     */
    public static double hpMultiplierForWave(int waveNumber) {
        if (waveNumber < 1) {
            throw new IllegalArgumentException("waveNumber must be >= 1");
        }
        return 1.0 + (waveNumber - 1) * HP_GROWTH_PER_WAVE;
    }

    /**
     * Returns how many waves the stage has, or {@code -1} in Infinite Mode.
     *
     * @return the number of waves, or {@code -1} when infinite
     */
    public int getTotalWaves() {
        return infiniteGenerator != null ? -1 : waves.size();
    }

    /**
     * Returns whether this wave manager runs endlessly in Infinite Mode.
     *
     * @return {@code true} if infinite
     */
    public boolean isInfinite() {
        return infiniteGenerator != null;
    }

    /**
     * Returns how many waves have been fully cleared so far.
     *
     * @return cleared wave count ({@code >= 0})
     */
    public int getWavesCleared() {
        if (infiniteGenerator != null) {
            return waveIndex;
        }
        return finished ? waves.size() : waveIndex;
    }

    /**
     * Returns whether the last wave is over: all sent and all gone from the map.
     *
     * @return {@code true} when there is nothing more to send
     */
    public boolean isFinished() {
        return finished;
    }

    /**
     * Returns whether the stage is in a break between waves.
     *
     * @return {@code true} during a break
     */
    public boolean isInBreak() {
        return inBreak && !finished;
    }

    /**
     * Returns the seconds until the next wave, so the GUI can show a countdown.
     *
     * @return seconds left in the break, {@code 0} while a wave is running
     */
    public double getBreakTimeLeft() {
        return isInBreak() ? Math.max(0, breakTimer) : 0;
    }
}
