package animetd.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/**
 * Writes the {@link PlayerProfile} to a JSON file and reads it back.
 *
 * <p>The file is {@code ~/.animetd/save.json} (in the user's home folder, so it works
 * the same from the IDE and from the jar). Tests give their own path.</p>
 *
 * <pre>
 * load():  no file            -> new PlayerProfile()
 *          good file          -> the saved profile
 *          broken file        -> renamed to save.json.bak, new PlayerProfile()
 * save():  writes save.json.tmp first, then moves it over save.json
 * </pre>
 *
 * <p>When to save (the caller decides): after a stage is cleared
 * ({@code recordClear}), after a gacha pull, and after the team is changed.</p>
 *
 * <p>Why this class knows nothing about gems or units: {@link PlayerProfile} turns
 * itself into a map ({@link Saveable}), and this class only turns that map into text and
 * back. So the file format can change without touching the game rules.</p>
 */
public class SaveManager {

    /** File name of the save. */
    public static final String FILE_NAME = "save.json";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() { }.getType();

    private final Path file;

    /**
     * Creates a save manager for {@code ~/.animetd/save.json}.
     */
    public SaveManager() {
        this(Path.of(System.getProperty("user.home"), ".animetd", FILE_NAME));
    }

    /**
     * Creates a save manager for any file, for tests.
     *
     * @param file the save file
     * @throws IllegalArgumentException if {@code file} is null
     */
    public SaveManager(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("file must not be null");
        }
        this.file = file;
    }

    /**
     * Returns the save file this manager uses.
     *
     * @return the path
     */
    public Path getFile() {
        return file;
    }

    /**
     * Writes the profile. A crash while writing cannot leave a half-written save,
     * because the new text goes to a temporary file that then replaces the old one.
     *
     * @param profile the profile to save
     * @throws IllegalArgumentException if {@code profile} is null
     * @throws UncheckedIOException     if the file cannot be written
     */
    public void save(PlayerProfile profile) {
        if (profile == null) {
            throw new IllegalArgumentException("profile must not be null");
        }
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(profile.toSaveData()), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot write " + file, e);
        }
    }

    /**
     * Reads the profile. Never fails because of a bad file: a missing file gives a new
     * player, and a broken file is kept as {@code .bak} and also gives a new player.
     *
     * @return the saved profile, or a new one
     * @throws UncheckedIOException if the file exists but cannot be read at all
     */
    public PlayerProfile load() {
        if (!Files.exists(file)) {
            return new PlayerProfile();
        }
        String text;
        try {
            text = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + file, e);
        }
        try {
            Map<String, Object> data = GSON.fromJson(text, MAP_TYPE);
            if (data == null) {
                throw new IllegalArgumentException("save file is empty");
            }
            return PlayerProfile.fromSaveData(data);
        } catch (JsonParseException | IllegalArgumentException e) {
            backUpBrokenFile();
            return new PlayerProfile();
        }
    }

    /**
     * Returns the path of the backup made from a broken save.
     *
     * @return {@code save.json.bak} next to the save
     */
    public Path getBackupFile() {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    private void backUpBrokenFile() {
        try {
            Files.move(file, getBackupFile(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot back up broken save " + file, e);
        }
    }
}
