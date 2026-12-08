package animetd.data;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests gems, unlocking, stars and the save data round trip of {@link PlayerProfile}.
 */
class PlayerProfileTest {

    @Test
    @DisplayName("A new player has 0 gems and only stage 1 open")
    void newPlayer() {
        PlayerProfile p = new PlayerProfile();
        assertEquals(0, p.getGems());
        assertTrue(p.isUnlocked(StageId.STAGE_1));
        assertFalse(p.isUnlocked(StageId.STAGE_2));
        assertFalse(p.isUnlocked(StageId.STAGE_3));
        assertEquals(0, p.getBestStars(StageId.STAGE_1));
    }

    @Test
    @DisplayName("Stars: 20 HP = 3, 17 to 19 = 2, 1 to 16 = 1, 0 = 0, out of range throws")
    void stars() {
        assertEquals(3, PlayerProfile.starsFor(20));
        assertEquals(2, PlayerProfile.starsFor(19));
        assertEquals(2, PlayerProfile.starsFor(17));
        assertEquals(1, PlayerProfile.starsFor(16));
        assertEquals(1, PlayerProfile.starsFor(1));
        assertEquals(0, PlayerProfile.starsFor(0));
        assertThrows(IllegalArgumentException.class, () -> PlayerProfile.starsFor(-1));
        assertThrows(IllegalArgumentException.class, () -> PlayerProfile.starsFor(21));
    }

    @Test
    @DisplayName("Clearing a stage pays its gems once in full, replays pay 20%, and opens the next stage")
    void clearAndReplay() {
        PlayerProfile p = new PlayerProfile();
        assertEquals(100, p.recordClear(StageId.STAGE_1, 18));
        assertTrue(p.isCleared(StageId.STAGE_1));
        assertTrue(p.isUnlocked(StageId.STAGE_2));
        assertFalse(p.isUnlocked(StageId.STAGE_3));
        assertEquals(20, p.recordClear(StageId.STAGE_1, 20));
        assertEquals(150, p.recordClear(StageId.STAGE_2, 10));
        assertTrue(p.isUnlocked(StageId.STAGE_3));
        assertEquals(200, p.recordClear(StageId.STAGE_3, 20));
        assertEquals(40, p.recordClear(StageId.STAGE_3, 20));
        assertEquals(100 + 20 + 150 + 200 + 40, p.getGems());
    }

    @Test
    @DisplayName("Best stars never go down")
    void bestStarsKeepMax() {
        PlayerProfile p = new PlayerProfile();
        p.recordClear(StageId.STAGE_1, 18);
        assertEquals(2, p.getBestStars(StageId.STAGE_1));
        p.recordClear(StageId.STAGE_1, 20);
        assertEquals(3, p.getBestStars(StageId.STAGE_1));
        p.recordClear(StageId.STAGE_1, 3);
        assertEquals(3, p.getBestStars(StageId.STAGE_1));
    }

    @Test
    @DisplayName("A locked stage, a loss, or null cannot be recorded and change nothing")
    void rejectsBadClears() {
        PlayerProfile p = new PlayerProfile();
        assertThrows(IllegalStateException.class, () -> p.recordClear(StageId.STAGE_2, 20));
        assertThrows(IllegalArgumentException.class, () -> p.recordClear(StageId.STAGE_1, 0));
        assertThrows(IllegalArgumentException.class, () -> p.recordClear(null, 20));
        assertThrows(IllegalArgumentException.class, () -> p.isUnlocked(null));
        assertEquals(0, p.getGems());
        assertFalse(p.isCleared(StageId.STAGE_1));
    }

    @Test
    @DisplayName("toSaveData then fromSaveData gives the same profile")
    void roundTrip() {
        PlayerProfile p = new PlayerProfile();
        p.recordClear(StageId.STAGE_1, 20);
        p.recordClear(StageId.STAGE_2, 17);
        Map<String, Object> data = p.toSaveData();
        assertEquals(250, data.get("gems"));
        assertEquals(List.of("STAGE_1", "STAGE_2"), data.get("cleared"));

        PlayerProfile back = PlayerProfile.fromSaveData(data);
        assertEquals(250, back.getGems());
        assertTrue(back.isUnlocked(StageId.STAGE_3));
        assertEquals(3, back.getBestStars(StageId.STAGE_1));
        assertEquals(2, back.getBestStars(StageId.STAGE_2));
        assertEquals(data, back.toSaveData());
    }

    @Test
    @DisplayName("Numbers read back as doubles (like from JSON) work; broken data is rejected")
    void fromJsonLikeData() {
        PlayerProfile p = PlayerProfile.fromSaveData(Map.of(
                "gems", 120.0, "cleared", List.of("STAGE_1"), "stars", Map.of("STAGE_1", 3.0)));
        assertEquals(120, p.getGems());
        assertEquals(3, p.getBestStars(StageId.STAGE_1));
        assertEquals(0, PlayerProfile.fromSaveData(Map.of()).getGems());

        assertThrows(IllegalArgumentException.class, () -> PlayerProfile.fromSaveData(null));
        assertThrows(IllegalArgumentException.class,
                () -> PlayerProfile.fromSaveData(Map.of("gems", "lots")));
        assertThrows(IllegalArgumentException.class,
                () -> PlayerProfile.fromSaveData(Map.of("gems", -5)));
        assertThrows(IllegalArgumentException.class,
                () -> PlayerProfile.fromSaveData(Map.of("cleared", List.of("STAGE_9"))));
        assertThrows(IllegalArgumentException.class,
                () -> PlayerProfile.fromSaveData(Map.of("stars", Map.of("STAGE_1", 4))));
    }
}
