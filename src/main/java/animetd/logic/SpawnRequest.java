package animetd.logic;

import animetd.entity.EnemyType;

/**
 * One enemy that {@link WaveManager} wants sent now, and on which road.
 *
 * <p>Why not create the enemy in {@code WaveManager}: it does not know the roads as
 * {@link Path} objects, only their numbers. {@link GameState} owns the roads, so it turns
 * the request into a real enemy with {@code type.create(paths.get(pathIndex))}.</p>
 *
 * @param type      which enemy
 * @param pathIndex which road, {@code 0} for the first
 */
public record SpawnRequest(EnemyType type, int pathIndex) {
}
