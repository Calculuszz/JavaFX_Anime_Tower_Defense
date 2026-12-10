package animetd.data;

import java.util.List;

/**
 * Everything needed to play one stage, read from a JSON file such as
 * {@code /data/stage1.json} by {@link StageLoader}.
 *
 * <pre>
 * {
 *   "name": "Forest Road",
 *   "startMoney": 300,
 *   "paths": [ [[0, 96], [352, 96], ...],          road 0
 *              [[0, 480], [224, 480], ...] ],      road 1 (optional)
 *   "waves": [ { "groups": [ { "type": "NORMAL", "count": 5, "interval": 1.5, "path": 1 } ] }, ... ],
 *   "zones": [ { "type": "ARCHER_ONLY", "from": [5, 2], "to": [6, 3] } ]   (optional, in tiles)
 * }
 * </pre>
 *
 * <p>A stage can have several roads ("layers"). Each {@link SpawnGroup} says which road
 * its enemies walk on. Every road ends at the same base, so any enemy that gets through
 * hurts the same base HP.</p>
 *
 * @param name       stage name shown to the player
 * @param startMoney money the player starts with, {@code 0} or greater
 * @param paths      the roads, each a list of {@code [x, y]} points in map pixels, at least one
 * @param waves      the waves in order, at least one
 * @param zones      placement zones (see {@link ZoneData}), empty if the stage has none
 */
public record StageData(String name, int startMoney, List<double[][]> paths, List<WaveData> waves,
                        List<ZoneData> zones) {

    /**
     * Makes a stage without zones, so code written before zones existed still works.
     *
     * @param name       stage name
     * @param startMoney starting money
     * @param paths      the roads
     * @param waves      the waves
     */
    public StageData(String name, int startMoney, List<double[][]> paths, List<WaveData> waves) {
        this(name, startMoney, paths, waves, List.of());
    }

    /**
     * Returns the first road. Most code and tests only need one road.
     *
     * @return the points of road {@code 0}
     */
    public double[][] path() {
        return paths.get(0);
    }
}
