package animetd.data;

import java.util.Map;

/**
 * Anything whose state is written to the save file, such as the player's gems,
 * owned units and unlocked stages.
 *
 * <p>Why a map of plain values: the save code can turn a map of strings, numbers, lists
 * and nested maps into a file without knowing each class. Each class only has to say
 * which of its values matter. This keeps file handling in one place.</p>
 */
public interface Saveable {

    /**
     * Returns the values to save, keyed by name, for example {@code "gems" -> 120}.
     * Values should be strings, numbers, booleans, lists or nested maps.
     *
     * @return a new map, never {@code null}
     */
    Map<String, Object> toSaveData();
}
