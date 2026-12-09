package animetd.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persistent audio settings (BGM and SFX volumes).
 *
 * <p>Implements {@link Saveable} alongside {@link PlayerProfile} so settings can be
 * serialized to JSON in {@code ~/.animetd/settings.json} without depending on JavaFX.
 * Missing or broken files safely fall back to default volumes.</p>
 */
public class GameSettings implements Saveable {

    /** Default BGM volume (0.0 to 1.0). */
    public static final double DEFAULT_BGM_VOLUME = 0.55;

    /** Default SFX volume (0.0 to 1.0). */
    public static final double DEFAULT_SFX_VOLUME = 0.70;

    /** File name used in the user's {@code .animetd} folder. */
    public static final String FILE_NAME = "settings.json";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() { }.getType();

    private double bgmVolume;
    private double sfxVolume;
    private boolean fullscreen;

    /**
     * Creates settings with the default BGM and SFX volumes (windowed mode).
     */
    public GameSettings() {
        this(DEFAULT_BGM_VOLUME, DEFAULT_SFX_VOLUME, false);
    }

    /**
     * Creates settings with the given volumes (clamped to {@code [0.0, 1.0]}).
     *
     * @param bgmVolume background music volume
     * @param sfxVolume sound effect volume
     */
    public GameSettings(double bgmVolume, double sfxVolume) {
        this(bgmVolume, sfxVolume, false);
    }

    /**
     * Creates settings with the given volumes and display mode.
     *
     * @param bgmVolume  background music volume
     * @param sfxVolume  sound effect volume
     * @param fullscreen {@code true} to start in fullscreen mode
     */
    public GameSettings(double bgmVolume, double sfxVolume, boolean fullscreen) {
        this.bgmVolume = clamp(bgmVolume);
        this.sfxVolume = clamp(sfxVolume);
        this.fullscreen = fullscreen;
    }

    /**
     * Returns the default settings file path ({@code ~/.animetd/settings.json}).
     *
     * @return default settings path
     */
    public static Path defaultFile() {
        return Path.of(System.getProperty("user.home"), ".animetd", FILE_NAME);
    }

    /**
     * Returns the background music volume from {@code 0.0} (muted) to {@code 1.0} (full).
     *
     * @return BGM volume
     */
    public double getBgmVolume() {
        return bgmVolume;
    }

    /**
     * Sets the background music volume, clamped to {@code [0.0, 1.0]}.
     *
     * @param bgmVolume new BGM volume
     */
    public void setBgmVolume(double bgmVolume) {
        this.bgmVolume = clamp(bgmVolume);
    }

    /**
     * Returns the sound effect volume from {@code 0.0} (muted) to {@code 1.0} (full).
     *
     * @return SFX volume
     */
    public double getSfxVolume() {
        return sfxVolume;
    }

    /**
     * Sets the sound effect volume, clamped to {@code [0.0, 1.0]}.
     *
     * @param sfxVolume new SFX volume
     */
    public void setSfxVolume(double sfxVolume) {
        this.sfxVolume = clamp(sfxVolume);
    }

    /**
     * Returns whether fullscreen mode is enabled.
     *
     * @return {@code true} for fullscreen, {@code false} for 1280x720 windowed
     */
    public boolean isFullscreen() {
        return fullscreen;
    }

    /**
     * Sets whether fullscreen mode is enabled.
     *
     * @param fullscreen {@code true} for fullscreen
     */
    public void setFullscreen(boolean fullscreen) {
        this.fullscreen = fullscreen;
    }

    @Override
    public Map<String, Object> toSaveData() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("bgmVolume", bgmVolume);
        data.put("sfxVolume", sfxVolume);
        data.put("fullscreen", fullscreen);
        return data;
    }

    /**
     * Reconstructs settings from a plain map produced by {@link #toSaveData()}.
     *
     * @param data saved key-value map
     * @return reconstructed settings
     * @throws IllegalArgumentException if {@code data} is null or contains invalid values
     */
    public static GameSettings fromSaveData(Map<String, Object> data) {
        if (data == null) {
            throw new IllegalArgumentException("data must not be null");
        }
        try {
            double bgm = ((Number) data.getOrDefault("bgmVolume", DEFAULT_BGM_VOLUME)).doubleValue();
            double sfx = ((Number) data.getOrDefault("sfxVolume", DEFAULT_SFX_VOLUME)).doubleValue();
            Object fsObj = data.getOrDefault("fullscreen", Boolean.FALSE);
            boolean fs = fsObj instanceof Boolean b && b;
            if (Double.isNaN(bgm) || Double.isNaN(sfx)) {
                throw new IllegalArgumentException("volume must not be NaN");
            }
            return new GameSettings(bgm, sfx, fs);
        } catch (ClassCastException | NullPointerException e) {
            throw new IllegalArgumentException("settings data is broken: " + e.getMessage(), e);
        }
    }

    /**
     * Loads settings from the default file, returning defaults if missing or broken.
     *
     * @return loaded or default settings
     */
    public static GameSettings load() {
        return load(defaultFile());
    }

    /**
     * Loads settings from the given file, returning defaults if missing or broken.
     *
     * @param file path to read
     * @return loaded or default settings
     */
    public static GameSettings load(Path file) {
        if (file == null || !Files.exists(file)) {
            return new GameSettings();
        }
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            Map<String, Object> data = GSON.fromJson(text, MAP_TYPE);
            if (data == null) {
                return new GameSettings();
            }
            return fromSaveData(data);
        } catch (IOException | JsonParseException | IllegalArgumentException e) {
            System.err.println("[GameSettings] cannot load " + file + ", using defaults: " + e.getMessage());
            return new GameSettings();
        }
    }

    /**
     * Saves these settings to the default file. Errors are logged rather than crashing the game.
     */
    public void save() {
        save(defaultFile());
    }

    /**
     * Saves these settings atomically to the given file.
     *
     * @param file target file path
     * @return {@code true} if saved successfully, {@code false} if an I/O error occurred
     */
    public boolean save(Path file) {
        if (file == null) {
            return false;
        }
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(toSaveData()), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            System.err.println("[GameSettings] cannot write " + file + ": " + e.getMessage());
            return false;
        }
    }

    private static double clamp(double v) {
        if (Double.isNaN(v)) {
            return 0.5;
        }
        return Math.max(0.0, Math.min(1.0, v));
    }
}
