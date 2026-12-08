package animetd.entity;

import animetd.logic.Path;

/**
 * The kinds of enemy a wave can send.
 *
 * <p>The stage JSON names enemies with these exact words, for example
 * {@code "type": "TANK"}, and Gson turns the text into the enum value. Like
 * {@link UnitType}, this enum is the one place that knows which class to {@code new}.</p>
 */
public enum EnemyType {
    /** Average HP and speed. */
    NORMAL,
    /** Low HP, twice as fast. */
    FAST,
    /** High HP and armor, slow. */
    TANK,
    /** Flies, so only some units can hit it. */
    FLYING,
    /** Huge HP, summons minions. */
    BOSS,
    /** Blocks the first 3 hits completely. */
    SHIELD,
    /** Periodically heals nearby allies within 128 px. */
    HEALER,
    /** Splits into 2 smaller, faster enemies on death (2 generations). */
    SPLITTER;

    /**
     * Creates a new enemy of this kind at the start of the path.
     *
     * @param path the road it will walk
     * @return a new enemy, never {@code null}
     */
    public Enemy create(Path path) {
        return switch (this) {
            case NORMAL -> new NormalEnemy(path);
            case FAST -> new FastEnemy(path);
            case TANK -> new TankEnemy(path);
            case FLYING -> new FlyingEnemy(path);
            case BOSS -> new BossEnemy(path);
            case SHIELD -> new ShieldEnemy(path);
            case HEALER -> new HealerEnemy(path);
            case SPLITTER -> new SplitterEnemy(path);
        };
    }
}
