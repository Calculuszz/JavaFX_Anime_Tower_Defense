package animetd.util;

import animetd.entity.UnitType;
import animetd.sound.SoundManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that every unit sprite, enemy sprite, projectile, stage background, BGM track,
 * and SFX clip referenced by the game exists on the classpath (and therefore inside the jar).
 */
class AssetCompletenessTest {

    @Test
    @DisplayName("All 16 unit sprites exist in resources")
    void allUnitSpritesExist() {
        for (UnitType type : UnitType.values()) {
            String path = ResourceLoader.spritePath(type.getSpriteKey());
            assertTrue(ResourceLoader.exists(path), "Missing unit sprite: " + path);
        }
    }

    @Test
    @DisplayName("All enemy, boss, splitter, and projectile sprites exist in resources")
    void allEnemyAndProjectileSpritesExist() {
        List<String> keys = List.of(
                "enemy/normal", "enemy/fast", "enemy/tank", "enemy/flying",
                "enemy/boss", "enemy/shield", "enemy/healer",
                "enemy/splitter", "enemy/splitter_small", "enemy/splitter_tiny",
                "projectile/arrow"
        );
        for (String key : keys) {
            String path = ResourceLoader.spritePath(key);
            assertTrue(ResourceLoader.exists(path), "Missing sprite: " + path);
        }
    }

    @Test
    @DisplayName("Menu and all 8 stage backgrounds exist in resources")
    void allBackgroundsExist() {
        for (String bg : List.of(
                "images/menu_background.png",
                "images/stage_forest.png",
                "images/stage_sakura.png",
                "images/stage_valley.png",
                "images/stage_ruins.png",
                "images/stage_frozen.png",
                "images/stage_sky.png",
                "images/stage_magma.png",
                "images/stage_demon.png")) {
            assertTrue(ResourceLoader.exists(bg), "Missing background: " + bg);
        }
    }

    @Test
    @DisplayName("All 3 BGM tracks and all SFX clips exist in resources")
    void allAudioAssetsExist() {
        for (SoundManager.BgmTrack track : SoundManager.BgmTrack.values()) {
            assertTrue(ResourceLoader.exists(track.getResourcePath()),
                    "Missing BGM: " + track.getResourcePath());
        }
        for (SoundManager.Sfx sfx : SoundManager.Sfx.values()) {
            assertTrue(ResourceLoader.exists(sfx.getResourcePath()),
                    "Missing SFX: " + sfx.getResourcePath());
        }
    }
}
