package animetd.data;

import java.util.List;

/**
 * Everything needed to play one stage, read from a JSON file such as
 * {@code /data/stage1.json} by {@link StageLoader}.
 *
 * <pre>
 * {
 *   "startMoney": 300,
 *   "path": [[0, 96], [352, 96], ...],
 *   "waves": [ { "groups": [ { "type": "NORMAL", "count": 5, "interval": 1.5 } ] }, ... ]
 * }
 * </pre>
 *
 * @param startMoney money the player starts with, {@code 0} or greater
 * @param path       the road as {@code [x, y]} points in map pixels, at least two
 * @param waves      the waves in order, at least one
 */
public record StageData(int startMoney, double[][] path, List<WaveData> waves) {
}
