package animetd.sound;

import animetd.data.GameSettings;
import animetd.util.ResourceLoader;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Plays looping background music (BGM) and one-shot sound effects (SFX) from the classpath,
 * applying live volume levels from {@link GameSettings}.
 *
 * <p>BGM uses {@code javax.sound.sampled.Clip} loaded directly from
 * {@code getResourceAsStream}, so it loops reliably from inside a fat jar on all platforms.
 * Any missing file or audio-device error is logged and skipped without crashing the game.</p>
 */
public class SoundManager {

    /** Background music tracks available in the game. */
    public enum BgmTrack {
        /** Calm theme for menus, team, stage select and summon screens. */
        MENU("sounds/bgm_menu.wav"),
        /** Energetic theme during normal stage waves. */
        BATTLE("sounds/bgm_battle.wav"),
        /** Dramatic theme when a boss is active on the field. */
        BOSS("sounds/bgm_boss.wav");

        private final String resourcePath;

        BgmTrack(String resourcePath) {
            this.resourcePath = resourcePath;
        }

        /**
         * Returns the asset path of this track.
         *
         * @return path relative to the asset root
         */
        public String getResourcePath() {
            return resourcePath;
        }
    }

    /** Sound effect identifiers. */
    public enum Sfx {
        /** Button click sound. */
        CLICK("sounds/ui_click.wav"),
        /** Placing a unit on a tile. */
        PLACE("sounds/unit_place.wav"),
        /** Unit attack sound (generic fallback). */
        ATTACK("sounds/unit_attack.wav"),
        /** Swordsman metallic blade slash. */
        ATTACK_SWORD("sounds/attack_sword.wav"),
        /** Archer bowstring twang. */
        ATTACK_BOW("sounds/attack_bow.wav"),
        /** Mage arcane blast. */
        ATTACK_MAGIC("sounds/attack_magic.wav"),
        /** Unit skill activation sound. */
        SKILL("sounds/unit_skill.wav"),
        /** Unit upgrade chime. */
        UPGRADE("sounds/unit_upgrade.wav"),
        /** Unit sell coin sound. */
        SELL("sounds/unit_sell.wav"),
        /** Enemy defeated pop. */
        ENEMY_DIE("sounds/enemy_die.wav"),
        /** Gacha summon fanfare. */
        SUMMON("sounds/summon.wav"),
        /** High-rarity Legendary/Mythic summon fanfare. */
        SUMMON_MYTHIC("sounds/summon_mythic.wav"),
        /** Stage victory fanfare. */
        VICTORY("sounds/victory.wav"),
        /** Stage defeat chord. */
        DEFEAT("sounds/defeat.wav");

        private final String resourcePath;

        Sfx(String resourcePath) {
            this.resourcePath = resourcePath;
        }

        /**
         * Returns the asset path of this sound effect.
         *
         * @return path relative to the asset root
         */
        public String getResourcePath() {
            return resourcePath;
        }
    }

    private final GameSettings settings;
    private final ExecutorService bgmExecutor;
    private volatile BgmTrack currentTrack;
    private Clip currentClip;
    private long lastAttackSfxNanos;
    private static final long MIN_ATTACK_SFX_GAP_NANOS = 110_000_000L;

    /**
     * Creates a sound manager bound to the given settings.
     *
     * @param settings volume settings; if null, default settings are used
     */
    public SoundManager(GameSettings settings) {
        this.settings = settings != null ? settings : new GameSettings();
        this.bgmExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "animetd-bgm");
            t.setDaemon(true);
            return t;
        });
    }

    /**
     * Returns the active settings object.
     *
     * @return the settings
     */
    public GameSettings getSettings() {
        return settings;
    }

    /**
     * Starts looping the given BGM track on a background daemon thread so the JavaFX UI
     * thread is never blocked by audio-device initialization. If that track is already
     * playing, nothing restarts.
     *
     * @param track the BGM track to play
     */
    public void playBgm(BgmTrack track) {
        if (track == null || track == currentTrack) {
            return;
        }
        currentTrack = track;
        bgmExecutor.execute(() -> openAndLoopTrack(track));
    }

    private void openAndLoopTrack(BgmTrack track) {
        if (track != currentTrack) {
            return;
        }
        closeCurrentClip();
        String classpath = ResourceLoader.toClasspath(track.getResourcePath());
        try (InputStream raw = SoundManager.class.getResourceAsStream(classpath)) {
            if (raw == null) {
                System.err.println("[SoundManager] BGM not found: " + classpath);
                return;
            }
            try (BufferedInputStream buffered = new BufferedInputStream(raw);
                 AudioInputStream audioIn = AudioSystem.getAudioInputStream(buffered)) {
                Clip clip = AudioSystem.getClip();
                clip.open(audioIn);
                if (track != currentTrack) {
                    clip.close();
                    return;
                }
                applyGain(clip, settings.getBgmVolume());
                clip.loop(Clip.LOOP_CONTINUOUSLY);
                synchronized (this) {
                    currentClip = clip;
                }
            }
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException | RuntimeException e) {
            System.err.println("[SoundManager] cannot play BGM " + classpath + ": " + e.getMessage());
        }
    }

    /**
     * Stops the currently playing BGM track and releases its audio line.
     */
    public void stopBgm() {
        currentTrack = null;
        bgmExecutor.execute(this::closeCurrentClip);
    }

    private synchronized void closeCurrentClip() {
        if (currentClip != null) {
            try {
                currentClip.stop();
                currentClip.close();
            } catch (RuntimeException ignored) {
                // Ignore audio line shutdown issues.
            }
            currentClip = null;
        }
    }

    /**
     * Plays a one-shot sound effect at the current SFX volume.
     *
     * @param sfx the sound effect to play
     */
    public void playSfx(Sfx sfx) {
        if (sfx == null) {
            return;
        }
        double vol = settings.getSfxVolume();
        if (vol <= 0.001) {
            return;
        }
        if (sfx == Sfx.ATTACK || sfx == Sfx.ATTACK_SWORD
                || sfx == Sfx.ATTACK_BOW || sfx == Sfx.ATTACK_MAGIC) {
            long now = System.nanoTime();
            if (now - lastAttackSfxNanos < MIN_ATTACK_SFX_GAP_NANOS) {
                return;
            }
            lastAttackSfxNanos = now;
        }
        ResourceLoader.playSound(sfx.getResourcePath(), vol);
    }

    /**
     * Updates the BGM volume immediately (affects the currently playing track).
     *
     * @param volume volume from {@code 0.0} to {@code 1.0}
     */
    public synchronized void setBgmVolume(double volume) {
        settings.setBgmVolume(volume);
        if (currentClip != null) {
            applyGain(currentClip, settings.getBgmVolume());
        }
    }

    /**
     * Updates the SFX volume immediately.
     *
     * @param volume volume from {@code 0.0} to {@code 1.0}
     */
    public void setSfxVolume(double volume) {
        settings.setSfxVolume(volume);
    }

    /**
     * Persists the current volume settings to disk.
     */
    public void saveSettings() {
        settings.save();
    }

    /**
     * Returns the currently playing BGM track, or {@code null} if stopped.
     *
     * @return current BGM track
     */
    public BgmTrack getCurrentTrack() {
        return currentTrack;
    }

    private static void applyGain(Clip clip, double linearVolume) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        if (linearVolume <= 0.001) {
            gain.setValue(gain.getMinimum());
        } else {
            float dB = (float) (20.0 * Math.log10(linearVolume));
            float clamped = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
            gain.setValue(clamped);
        }
    }
}
