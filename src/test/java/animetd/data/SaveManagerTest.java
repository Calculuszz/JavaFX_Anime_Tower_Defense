package animetd.data;

import animetd.entity.UnitLine;
import animetd.entity.UnitType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests saving to and loading from a real file in a temporary folder (JUnit deletes it).
 */
class SaveManagerTest {

    @TempDir
    Path dir;

    @Test
    @DisplayName("No file yet: load gives a new player")
    void missingFile() {
        SaveManager saves = new SaveManager(dir.resolve("save.json"));
        PlayerProfile p = saves.load();
        assertEquals(0, p.getGems());
        assertEquals(3, p.getFreePulls());
    }

    @Test
    @DisplayName("save then load gives the same profile, and creates missing folders")
    void roundTrip() throws Exception {
        SaveManager saves = new SaveManager(dir.resolve("sub/folder/save.json"));
        PlayerProfile p = new PlayerProfile();
        p.recordClear(StageId.STAGE_1, 20);
        new GachaPool(new java.util.Random(7)).pull(p);
        p.getInventory().add(UnitType.HAWKEYE);
        p.setTeamMember(UnitLine.ARCHER, UnitType.HAWKEYE);
        saves.save(p);
        assertTrue(Files.exists(saves.getFile()));
        assertFalse(Files.exists(dir.resolve("sub/folder/save.json.tmp")));

        PlayerProfile back = saves.load();
        assertEquals(p.toSaveData(), back.toSaveData());
        assertEquals(UnitType.HAWKEYE, back.getTeam().get(UnitLine.ARCHER));
        assertTrue(back.isUnlocked(StageId.STAGE_2));
    }

    @Test
    @DisplayName("A broken file is renamed to save.json.bak and a new player is returned")
    void brokenFile() throws Exception {
        Path file = dir.resolve("save.json");
        Files.writeString(file, "{ this is not json");
        SaveManager saves = new SaveManager(file);
        PlayerProfile p = saves.load();
        assertEquals(0, p.getGems());
        assertFalse(Files.exists(file));
        assertEquals("{ this is not json", Files.readString(saves.getBackupFile()));

        Files.writeString(file, "{ \"gems\": -10 }");     // valid JSON, wrong value
        assertEquals(0, saves.load().getGems());
        assertTrue(Files.exists(saves.getBackupFile()));
    }

    @Test
    @DisplayName("A save from step 4 (no gacha fields) loads with the gacha defaults")
    void oldSave() throws Exception {
        Path file = dir.resolve("save.json");
        Files.writeString(file, "{ \"gems\": 150, \"cleared\": [\"STAGE_1\"], \"stars\": {\"STAGE_1\": 2} }");
        PlayerProfile p = new SaveManager(file).load();
        assertEquals(150, p.getGems());
        assertEquals(3, p.getFreePulls());
        assertEquals(4, p.getInventory().size());
        assertTrue(p.isUnlocked(StageId.STAGE_2));
    }

    @Test
    @DisplayName("Null arguments are rejected")
    void nulls() {
        assertThrows(IllegalArgumentException.class, () -> new SaveManager(null));
        assertThrows(IllegalArgumentException.class,
                () -> new SaveManager(dir.resolve("x.json")).save(null));
    }
}
