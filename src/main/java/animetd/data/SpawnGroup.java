package animetd.data;

import animetd.entity.EnemyType;

/**
 * One group of identical enemies inside a wave, read from the stage JSON.
 *
 * <p>Enemy {@code i} (counting from 0) of the group appears
 * {@code delay + i * interval} seconds after the wave starts.
 * Example: {@code {"type": "FAST", "count": 3, "interval": 1.0, "delay": 8}} sends FAST
 * enemies at 8, 9 and 10 seconds. {@code delay} may be left out of the JSON and is then
 * {@code 0}.</p>
 *
 * <p>{@code path} says which road the group walks on when a stage has more than one
 * ({@code 0} = the first road in {@code "paths"}). Like {@code delay} it may be left out
 * and is then {@code 0}, so one-road stages do not need it.</p>
 *
 * <p>Why a record: this is plain data. A record gives the constructor, the getters
 * ({@code type()}, {@code count()} ...), {@code equals} and {@code toString} in one line,
 * and its fields cannot be changed after it is created.</p>
 *
 * @param type     which enemy to send
 * @param count    how many, at least {@code 1}
 * @param interval seconds between two enemies of this group, {@code 0} or greater
 * @param delay    seconds after the wave starts before the first one, {@code 0} or greater
 * @param path     index of the road in the stage's {@code paths}, {@code 0} or greater
 */
public record SpawnGroup(EnemyType type, int count, double interval, double delay, int path) {

    /**
     * Creates a group on the first road ({@code path = 0}). A record can have extra
     * constructors as long as they call the main one with {@code this(...)}.
     *
     * @param type     which enemy to send
     * @param count    how many
     * @param interval seconds between two enemies
     * @param delay    seconds before the first one
     */
    public SpawnGroup(EnemyType type, int count, double interval, double delay) {
        this(type, count, interval, delay, 0);
    }
}
