package animetd.logic;

/**
 * The overall state of a stage that is being played.
 */
public enum GameStatus {
    /** The stage is running and the game loop should call {@code update}. */
    RUNNING,
    /** The player opened the pause menu; time does not advance. */
    PAUSED,
    /** All waves were cleared while the base still had HP. */
    WON,
    /** The base HP reached zero. */
    LOST
}
