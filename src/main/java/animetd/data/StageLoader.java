package animetd.data;

import animetd.util.Constants;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads stage files (JSON) into {@link StageData} with the Gson library, then checks
 * the values.
 *
 * <p>Why Gson: it matches each JSON key to the record component with the same name and
 * builds the objects for us, so we do not write a JSON parser by hand.</p>
 *
 * <p>Why check after reading (fail fast): Gson happily builds an object from a file with
 * a typo, for example {@code "count": -3} or {@code "type": "TANKK"} (unknown names become
 * {@code null}). Checking here stops the game at load time with a clear message such as
 * {@code "wave 3 group 1: count must be at least 1"}, instead of a strange crash in the
 * middle of a wave.</p>
 *
 * <p><b>Zones.</b> The optional {@code "zones"} list holds rectangles in tiles (see
 * {@link ZoneData}). Each must have a known type and both corners inside the map.</p>
 */
public final class StageLoader {

    private static final Gson GSON = new Gson();

    /**
     * The file exactly as Gson reads it. It accepts both {@code "paths"} (many roads) and
     * the older {@code "path"} (one road), then {@link #toStageData} turns it into the
     * clean {@link StageData}. Keeping the raw shape private means the rest of the game
     * only ever sees one format.
     */
    private record RawStage(String name, int startMoney, double[][] path, List<double[][]> paths,
                            List<WaveData> waves, List<ZoneData> zones) {
    }

    private StageLoader() {
        // Only static methods.
    }

    /**
     * Loads a stage file from the resources folder.
     *
     * <p>Files are read with {@code getResourceAsStream}, not {@code new File(...)},
     * because inside the finished jar the file is packed in the jar, not in a folder.</p>
     *
     * @param resourcePath path inside {@code src/main/resources}, for example
     *                     {@code "/data/stage1.json"}
     * @return the checked stage data
     * @throws IllegalArgumentException if the file is missing, is not valid JSON, or has
     *                                  wrong values
     */
    public static StageData load(String resourcePath) {
        InputStream in = StageLoader.class.getResourceAsStream(resourcePath);
        if (in == null) {
            throw new IllegalArgumentException("stage file not found: " + resourcePath);
        }
        // try-with-resources closes the file even if reading throws.
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return parse(reader, resourcePath);
        } catch (IOException e) {
            throw new IllegalArgumentException("cannot read " + resourcePath, e);
        }
    }

    /**
     * Reads a stage from JSON text. Tests use this to try small stages without files.
     *
     * @param json the JSON text
     * @return the checked stage data
     * @throws IllegalArgumentException if the text is not valid JSON or has wrong values
     */
    public static StageData fromJson(String json) {
        if (json == null) {
            throw new IllegalArgumentException("json must not be null");
        }
        return parse(new StringReader(json), "json text");
    }

    private static StageData parse(Reader reader, String source) {
        RawStage raw;
        try {
            raw = GSON.fromJson(reader, RawStage.class);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException(source + " is not a valid stage: " + e.getMessage(), e);
        }
        if (raw == null) {
            throw new IllegalArgumentException(source + " is empty");
        }
        StageData data = toStageData(raw);
        validate(data);
        return data;
    }

    private static StageData toStageData(RawStage raw) {
        List<double[][]> paths = new ArrayList<>();
        if (raw.paths() != null) {
            paths.addAll(raw.paths());
        } else if (raw.path() != null) {
            paths.add(raw.path());
        }
        String name = raw.name() == null ? "Unnamed stage" : raw.name();
        List<ZoneData> zones = raw.zones() == null ? List.of() : raw.zones();
        return new StageData(name, raw.startMoney(), List.copyOf(paths), raw.waves(), zones);
    }

    private static void validate(StageData data) {
        if (data.startMoney() < 0) {
            throw new IllegalArgumentException("startMoney must not be negative");
        }
        if (data.paths().isEmpty()) {
            throw new IllegalArgumentException("a stage needs at least 1 path");
        }
        for (int p = 0; p < data.paths().size(); p++) {
            validatePath(data.paths().get(p), "path " + p);
        }
        List<WaveData> waves = data.waves();
        if (waves == null || waves.isEmpty()) {
            throw new IllegalArgumentException("a stage needs at least 1 wave");
        }
        for (int w = 0; w < waves.size(); w++) {
            WaveData wave = waves.get(w);
            String where = "wave " + (w + 1);   // people count waves from 1
            if (wave == null || wave.groups() == null || wave.groups().isEmpty()) {
                throw new IllegalArgumentException(where + ": needs at least 1 group");
            }
            for (int g = 0; g < wave.groups().size(); g++) {
                validateGroup(wave.groups().get(g), where + " group " + (g + 1),
                        data.paths().size());
            }
        }
        for (int z = 0; z < data.zones().size(); z++) {
            validateZone(data.zones().get(z), "zone " + (z + 1));
        }
    }

    private static void validateZone(ZoneData zone, String where) {
        if (zone == null || zone.type() == null) {
            throw new IllegalArgumentException(where + ": unknown or missing zone type");
        }
        for (int[] corner : new int[][] {zone.from(), zone.to()}) {
            if (corner == null || corner.length != 2) {
                throw new IllegalArgumentException(where + ": from and to must be [col, row]");
            }
            if (corner[0] < 0 || corner[0] >= Constants.MAP_COLS
                    || corner[1] < 0 || corner[1] >= Constants.MAP_ROWS) {
                throw new IllegalArgumentException(where + ": tile " + corner[0] + "," + corner[1]
                        + " is outside the map");
            }
        }
    }

    private static void validatePath(double[][] path, String where) {
        if (path == null || path.length < 2) {
            throw new IllegalArgumentException(where + " needs at least 2 points");
        }
        for (int i = 0; i < path.length; i++) {
            if (path[i] == null || path[i].length != 2) {
                throw new IllegalArgumentException(where + " point " + (i + 1) + " must be [x, y]");
            }
        }
    }

    private static void validateGroup(SpawnGroup group, String where, int pathCount) {
        if (group == null) {
            throw new IllegalArgumentException(where + ": is empty");
        }
        if (group.type() == null) {
            throw new IllegalArgumentException(where + ": unknown or missing enemy type");
        }
        if (group.count() < 1) {
            throw new IllegalArgumentException(where + ": count must be at least 1");
        }
        if (group.interval() < 0 || group.delay() < 0) {
            throw new IllegalArgumentException(where + ": interval and delay must not be negative");
        }
        if (group.path() < 0 || group.path() >= pathCount) {
            throw new IllegalArgumentException(where + ": path " + group.path()
                    + " does not exist (the stage has " + pathCount + ")");
        }
    }
}
