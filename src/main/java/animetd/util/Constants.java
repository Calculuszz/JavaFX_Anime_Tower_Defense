package animetd.util;

/**
 * Numbers that the whole game shares, kept in one place.
 *
 * <p>Why a constants class: the logic side and the GUI side must agree on things like
 * the tile size. If each side typed {@code 64} on its own, changing the map size later
 * would mean hunting for every copy. Here there is exactly one copy to change.</p>
 *
 * <p>All positions in the game are in <b>pixels</b>, with {@code (0, 0)} at the top-left
 * corner of the map. The map is {@value #MAP_COLS} x {@value #MAP_ROWS} tiles of
 * {@value #TILE_SIZE} px, which is {@value #MAP_WIDTH} x {@value #MAP_HEIGHT} px. The
 * remaining {@value #HUD_HEIGHT} px of the 720 px window are left for the HUD.</p>
 *
 * <p>This class only holds constants, so it cannot be instantiated.</p>
 */
public final class Constants {

    /** Width and height of one map tile, in pixels. */
    public static final int TILE_SIZE = 64;

    /** Number of tile columns on the map. */
    public static final int MAP_COLS = 20;

    /** Number of tile rows on the map. */
    public static final int MAP_ROWS = 9;

    /** Width of the map in pixels ({@code MAP_COLS * TILE_SIZE}). */
    public static final int MAP_WIDTH = MAP_COLS * TILE_SIZE;

    /** Height of the map in pixels ({@code MAP_ROWS * TILE_SIZE}). */
    public static final int MAP_HEIGHT = MAP_ROWS * TILE_SIZE;

    /** Height of the window in pixels. */
    public static final int WINDOW_HEIGHT = 720;

    /** Pixels left below the map for the HUD ({@code WINDOW_HEIGHT - MAP_HEIGHT}). */
    public static final int HUD_HEIGHT = WINDOW_HEIGHT - MAP_HEIGHT;

    /** Most units the player can bring into one stage. */
    public static final int MAX_TEAM_SIZE = 6;

    /** HP the player's base starts each stage with. */
    public static final int MAX_BASE_HP = 20;

    /** Number of waves in every stage. */
    public static final int WAVES_PER_STAGE = 10;

    private Constants() {
        // Not meant to be created: use the constants directly, e.g. Constants.TILE_SIZE.
    }
}
