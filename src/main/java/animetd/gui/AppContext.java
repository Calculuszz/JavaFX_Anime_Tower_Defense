package animetd.gui;

import animetd.data.GachaPool;
import animetd.data.GameSettings;
import animetd.data.PlayerProfile;
import animetd.data.SaveManager;
import animetd.data.StageId;
import animetd.sound.SoundManager;

/**
 * Shared application state passed to every screen: the player's saved profile,
 * save manager, gacha pool, sound manager, and currently selected stage.
 *
 * <p>Keeping these in one context object avoids global singletons while ensuring every
 * screen reads and updates the exact same profile and audio settings.</p>
 */
public class AppContext {

    private final SaveManager saveManager;
    private final GachaPool gachaPool;
    private final SoundManager soundManager;
    private PlayerProfile profile;
    private StageId selectedStage = StageId.STAGE_1;
    private boolean infiniteMode;

    /**
     * Loads the saved profile and audio settings from disk (falling back to fresh
     * defaults if files are missing or damaged).
     */
    public AppContext() {
        this.saveManager = new SaveManager();
        this.profile = loadProfileSafely(saveManager);
        this.gachaPool = new GachaPool();
        this.soundManager = new SoundManager(GameSettings.load());
    }

    private static PlayerProfile loadProfileSafely(SaveManager manager) {
        try {
            return manager.load();
        } catch (RuntimeException e) {
            System.err.println("[AppContext] cannot load save file, starting fresh: " + e.getMessage());
            return new PlayerProfile();
        }
    }

    /**
     * Returns the active player profile.
     *
     * @return the profile
     */
    public PlayerProfile getProfile() {
        return profile;
    }

    /**
     * Returns the gacha pool used for summons.
     *
     * @return the gacha pool
     */
    public GachaPool getGachaPool() {
        return gachaPool;
    }

    /**
     * Returns the sound manager controlling BGM and SFX.
     *
     * @return the sound manager
     */
    public SoundManager getSoundManager() {
        return soundManager;
    }

    /**
     * Returns the stage currently selected to be played.
     *
     * @return the selected stage
     */
    public StageId getSelectedStage() {
        return selectedStage;
    }

    /**
     * Sets the stage to launch when entering {@link SceneId#GAME}.
     *
     * @param stage the stage to play
     */
    public void setSelectedStage(StageId stage) {
        if (stage != null) {
            this.selectedStage = stage;
        }
    }

    /**
     * Returns whether the next game session should launch in Infinite Mode.
     *
     * @return {@code true} for Infinite Mode, {@code false} for Campaign Mode
     */
    public boolean isInfiniteMode() {
        return infiniteMode;
    }

    /**
     * Sets whether the next game session launches in Infinite Mode.
     *
     * @param infiniteMode {@code true} for Infinite Mode
     */
    public void setInfiniteMode(boolean infiniteMode) {
        this.infiniteMode = infiniteMode;
    }

    /**
     * Saves the current profile to disk. I/O errors are logged instead of crashing.
     *
     * @return {@code true} if saved cleanly, {@code false} if an error occurred
     */
    public boolean saveProfile() {
        try {
            saveManager.save(profile);
            return true;
        } catch (RuntimeException e) {
            System.err.println("[AppContext] cannot save profile: " + e.getMessage());
            return false;
        }
    }

    /**
     * Replaces the current profile with a brand-new player profile and saves it.
     */
    public void resetProfile() {
        this.profile = new PlayerProfile();
        saveProfile();
    }
}
