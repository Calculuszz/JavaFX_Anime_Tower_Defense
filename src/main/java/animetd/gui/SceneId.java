package animetd.gui;

/**
 * Identifiers for every screen managed by {@link SceneManager}.
 */
public enum SceneId {
    /** Title screen with Play, Summon, Team, Settings and Exit. */
    MAIN_MENU,
    /** Stage selection screen showing the 3 stages and their progress. */
    STAGE_SELECT,
    /** Gacha summon screen with x1 / x10 pulls and reveal animations. */
    SUMMON,
    /** Team and unit inventory management screen. */
    TEAM,
    /** Active tower defense gameplay screen. */
    GAME,
    /** Phase 0 verification screen used by the {@code --smoke-test} check. */
    RESOURCE_TEST
}
