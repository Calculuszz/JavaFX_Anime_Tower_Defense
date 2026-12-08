package animetd.logic;

import animetd.data.SpawnGroup;
import animetd.data.WaveData;
import animetd.entity.EnemyType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the wave timetable with plain numbers, without a real stage.
 */
class WaveManagerTest {

    private static final double EPS = 1e-9;

    private static WaveData wave(SpawnGroup... groups) {
        return new WaveData(List.of(groups));
    }

    /** Wave 1: 5 NORMAL every 1.5 s. Wave 2: 6 NORMAL every 1.2 s, 3 FAST every 1 s after 8 s. */
    private final WaveManager waves = new WaveManager(List.of(
            wave(new SpawnGroup(EnemyType.NORMAL, 5, 1.5, 0)),
            wave(new SpawnGroup(EnemyType.NORMAL, 6, 1.2, 0),
                 new SpawnGroup(EnemyType.FAST, 3, 1.0, 8))));

    /** Calls update many times with a small step, like the game loop, and collects spawns. */
    private List<EnemyType> run(WaveManager manager, double seconds, boolean fieldEmpty) {
        List<EnemyType> all = new ArrayList<>();
        int steps = (int) Math.round(seconds / 0.1);
        for (int i = 0; i < steps; i++) {
            manager.update(0.1, fieldEmpty).forEach(r -> all.add(r.type()));
        }
        return all;
    }

    @Test
    @DisplayName("Wave 1 waits for the 10 s break before sending anything")
    void breakBeforeFirstWave() {
        assertTrue(waves.isInBreak());
        assertEquals(1, waves.getCurrentWave());
        assertEquals(2, waves.getTotalWaves());
        assertTrue(run(waves, 9.9, false).isEmpty());
        assertEquals(0.1, waves.getBreakTimeLeft(), 1e-6);
    }

    @Test
    @DisplayName("Wave 1 sends 5 NORMAL, 1.5 s apart")
    void firstWaveTiming() {
        waves.startNextWave();
        assertEquals(List.of(new SpawnRequest(EnemyType.NORMAL, 0)), waves.update(0.1, true));   // at 0 s
        assertTrue(run(waves, 1.3, false).isEmpty());                        // up to 1.4 s
        assertEquals(1, run(waves, 0.2, false).size());                      // 1.5 s
        assertEquals(3, run(waves, 4.5, false).size());                      // 3.0, 4.5, 6.0 s
        assertTrue(run(waves, 5, false).isEmpty());
    }

    @Test
    @DisplayName("The wave only ends when the map is empty, then a new break starts")
    void waitsForEmptyField() {
        waves.startNextWave();
        run(waves, 10, false);                      // all 5 sent, enemies still walking
        assertFalse(waves.isInBreak());
        assertEquals(1, waves.getCurrentWave());
        waves.update(0.1, true);                    // the map is empty now
        assertTrue(waves.isInBreak());
        assertEquals(2, waves.getCurrentWave());
        assertEquals(WaveManager.BREAK_SECONDS, waves.getBreakTimeLeft(), EPS);
    }

    @Test
    @DisplayName("Wave 2 sends 6 NORMAL then 3 FAST from second 8")
    void secondWave() {
        waves.startNextWave();
        run(waves, 10, true);                       // wave 1 done, break started
        waves.startNextWave();
        List<EnemyType> sent = run(waves, 11, false);
        assertEquals(9, sent.size());
        assertEquals(6, sent.stream().filter(t -> t == EnemyType.NORMAL).count());
        assertEquals(List.of(EnemyType.FAST, EnemyType.FAST, EnemyType.FAST), sent.subList(6, 9));
    }

    @Test
    @DisplayName("After the last wave is cleared the manager is finished and sends nothing")
    void finishes() {
        waves.startNextWave();
        run(waves, 10, true);
        waves.startNextWave();
        run(waves, 15, true);
        assertTrue(waves.isFinished());
        assertFalse(waves.isInBreak());
        assertEquals(2, waves.getCurrentWave());
        assertTrue(run(waves, 30, true).isEmpty());
    }

    @Test
    @DisplayName("A huge frame (5 s) sends every enemy that is due, none is lost")
    void bigFrame() {
        waves.startNextWave();
        assertEquals(4, waves.update(5, false).size());   // 0, 1.5, 3.0, 4.5 s
    }

    @Test
    @DisplayName("startNextWave does nothing while a wave is running")
    void skipOnlyInBreak() {
        waves.startNextWave();
        waves.update(0.1, false);
        waves.startNextWave();
        assertFalse(waves.isInBreak());
        assertEquals(0, waves.getBreakTimeLeft());
    }

    @Test
    @DisplayName("No waves means finished from the start; null is rejected")
    void emptyAndNull() {
        assertTrue(new WaveManager(List.of()).isFinished());
        assertThrows(IllegalArgumentException.class, () -> new WaveManager(null));
    }
}
