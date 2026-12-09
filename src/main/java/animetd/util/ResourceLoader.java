package animetd.util;

import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.media.AudioClip;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads images and sounds from the classpath, which means from inside the jar when
 * the game is run with {@code java -jar}. Paths are relative to the resources root,
 * for example {@code "images/test_sprite.png"} resolves to
 * {@code /assets/images/test_sprite.png}.
 *
 * <p>Loaded files are cached. A missing or broken file never crashes the game:
 * images fall back to a magenta checkerboard and sounds are skipped, and the problem
 * is reported on {@code System.err}.</p>
 */
public final class ResourceLoader {

    /** Folder inside the resources root that holds every asset. */
    public static final String ASSET_ROOT = "/assets/";

    /** Folder (under {@link #ASSET_ROOT}) for images. */
    public static final String IMAGE_FOLDER = "images/";

    /** Size in pixels of the placeholder used when an image is missing. */
    public static final int PLACEHOLDER_SIZE = 32;

    private static final Map<String, Image> IMAGE_CACHE = new HashMap<>();
    private static final Map<String, AudioClip> SOUND_CACHE = new HashMap<>();
    private static Image placeholder;

    private ResourceLoader() {
        // Utility class: no instances.
    }

    /**
     * Turns a path relative to the asset root into an absolute classpath path.
     * Backslashes are converted and an already absolute asset path is kept as is.
     *
     * @param path a path such as {@code "images/a.png"} or {@code "/assets/images/a.png"}
     * @return the absolute classpath path, for example {@code "/assets/images/a.png"}
     * @throws IllegalArgumentException if {@code path} is null or blank
     */
    public static String toClasspath(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("resource path must not be blank");
        }
        String clean = path.trim().replace('\\', '/');
        if (clean.startsWith(ASSET_ROOT)) {
            return clean;
        }
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        return ASSET_ROOT + clean;
    }

    /**
     * Returns the image path for a sprite key reported by a
     * {@link animetd.entity.Renderable}.
     *
     * @param spriteKey a key such as {@code "enemy/slime"}
     * @return the path relative to the asset root, for example {@code "images/enemy/slime.png"}
     */
    public static String spritePath(String spriteKey) {
        return IMAGE_FOLDER + spriteKey + ".png";
    }

    /**
     * Returns the multi-frame sprite sheet path for a sprite key.
     *
     * @param spriteKey a key such as {@code "unit/swordsman"}
     * @return the sheet path relative to the asset root, e.g. {@code "images/sheets/unit/swordsman.png"}
     */
    public static String sheetPath(String spriteKey) {
        return IMAGE_FOLDER + "sheets/" + spriteKey + ".png";
    }

    /**
     * Checks whether a resource exists on the classpath (inside the jar).
     *
     * @param path a path relative to the asset root
     * @return {@code true} if the resource can be opened
     */
    public static boolean exists(String path) {
        return ResourceLoader.class.getResource(toClasspath(path)) != null;
    }

    /**
     * Returns the URL of a resource, which works both from the build folder and from
     * inside the jar.
     *
     * @param path a path relative to the asset root
     * @return the URL, or {@code null} if the resource does not exist
     */
    public static URL getUrl(String path) {
        return ResourceLoader.class.getResource(toClasspath(path));
    }

    /**
     * Loads an image, using the cache after the first call. Must be called after the
     * JavaFX toolkit has started.
     *
     * @param path a path relative to the asset root, for example {@code "images/a.png"}
     * @return the image, or a placeholder image if the file is missing or broken
     */
    public static Image getImage(String path) {
        String key = toClasspath(path);
        Image cached = IMAGE_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Image image = loadImage(key);
        IMAGE_CACHE.put(key, image);
        return image;
    }

    /**
     * Returns whether {@link #getImage(String)} would return the missing-image placeholder.
     *
     * @param image an image returned by this class
     * @return {@code true} if it is the placeholder
     */
    public static boolean isPlaceholder(Image image) {
        return image != null && image == placeholder;
    }

    /**
     * Loads a short sound effect, using the cache after the first call.
     *
     * @param path a path relative to the asset root, for example {@code "sounds/ui_click.wav"}
     * @return the clip, or {@code null} if the file is missing or cannot be decoded
     */
    public static AudioClip getSound(String path) {
        String key = toClasspath(path);
        if (SOUND_CACHE.containsKey(key)) {
            return SOUND_CACHE.get(key);
        }
        AudioClip clip = null;
        URL url = ResourceLoader.class.getResource(key);
        if (url == null) {
            System.err.println("[ResourceLoader] sound not found: " + key);
        } else {
            try {
                clip = new AudioClip(url.toExternalForm());
            } catch (RuntimeException e) {
                System.err.println("[ResourceLoader] cannot load sound " + key + ": " + e.getMessage());
            }
        }
        SOUND_CACHE.put(key, clip);
        return clip;
    }

    /**
     * Plays a sound effect if it can be loaded. A missing sound is silently skipped.
     *
     * @param path   a path relative to the asset root
     * @param volume volume from {@code 0.0} to {@code 1.0}; values outside are clamped
     */
    public static void playSound(String path, double volume) {
        AudioClip clip = getSound(path);
        if (clip != null) {
            clip.play(Math.max(0, Math.min(1, volume)));
        }
    }

    private static Image loadImage(String key) {
        try (InputStream in = ResourceLoader.class.getResourceAsStream(key)) {
            if (in == null) {
                System.err.println("[ResourceLoader] image not found: " + key);
                return getPlaceholder();
            }
            Image image = new Image(in);
            if (image.isError()) {
                System.err.println("[ResourceLoader] cannot decode image: " + key);
                return getPlaceholder();
            }
            return image;
        } catch (IOException | RuntimeException e) {
            System.err.println("[ResourceLoader] cannot load image " + key + ": " + e.getMessage());
            return getPlaceholder();
        }
    }

    private static Image getPlaceholder() {
        if (placeholder == null) {
            WritableImage image = new WritableImage(PLACEHOLDER_SIZE, PLACEHOLDER_SIZE);
            PixelWriter writer = image.getPixelWriter();
            int cell = PLACEHOLDER_SIZE / 4;
            for (int y = 0; y < PLACEHOLDER_SIZE; y++) {
                for (int x = 0; x < PLACEHOLDER_SIZE; x++) {
                    boolean dark = ((x / cell) + (y / cell)) % 2 == 0;
                    writer.setColor(x, y, dark ? Color.MAGENTA : Color.BLACK);
                }
            }
            placeholder = image;
        }
        return placeholder;
    }
}
