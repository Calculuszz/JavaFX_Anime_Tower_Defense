package animetd.data;

import java.util.List;

/**
 * One wave of a stage: a list of enemy groups that run at the same time, each with its
 * own delay.
 *
 * @param groups the groups of this wave, at least one
 */
public record WaveData(List<SpawnGroup> groups) {
}
