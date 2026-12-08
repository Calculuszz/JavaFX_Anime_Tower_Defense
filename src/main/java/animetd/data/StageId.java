package animetd.data;

/**
 * The stages of the game, in play order.
 *
 * <p>Why an enum: the game has a fixed list of stages, just like the fixed list of
 * {@code UnitType}s. Each constant keeps its name, its JSON file and its gem reward, so
 * the GUI can draw the stage-select buttons with {@code StageId.values()}, and a typo in a
 * file name is caught by a test instead of at play time.</p>
 *
 * <pre>
 * STAGE_1 "Forest Road"   1 road            100 gems
 * STAGE_2 "Snake Valley"  2 roads           150 gems
 * STAGE_3 "Demon Gate"    3 roads, 2 bosses 200 gems
 * </pre>
 */
public enum StageId {
    /** Long winding road, one boss. */
    STAGE_1("Forest Road", "/data/stage1.json", 100),
    /** A long snake road plus a short second road from wave 4. */
    STAGE_2("Snake Valley", "/data/stage2.json", 150),
    /** Two crossing roads plus a third from wave 3, two bosses in wave 10. */
    STAGE_3("Demon Gate", "/data/stage3.json", 200);

    private final String displayName;
    private final String resourcePath;
    private final int gemReward;

    StageId(String displayName, String resourcePath, int gemReward) {
        this.displayName = displayName;
        this.resourcePath = resourcePath;
        this.gemReward = gemReward;
    }

    /**
     * Returns the name shown to the player.
     *
     * @return for example {@code "Snake Valley"}
     */
    public String getName() {
        return displayName;
    }

    /**
     * Returns the stage number counted from 1, for "Stage 2" on screen.
     *
     * @return {@code ordinal() + 1}
     */
    public int getNumber() {
        return ordinal() + 1;
    }

    /**
     * Returns the gems paid the first time this stage is cleared.
     *
     * @return 100, 150 or 200
     */
    public int getGemReward() {
        return gemReward;
    }

    /**
     * Returns the resource path of the stage file.
     *
     * @return for example {@code "/data/stage2.json"}
     */
    public String getResourcePath() {
        return resourcePath;
    }

    /**
     * Reads and checks this stage's JSON file.
     *
     * @return the stage data, ready for {@code new GameState(...)}
     * @throws IllegalArgumentException if the file is missing or wrong
     */
    public StageData load() {
        return StageLoader.load(resourcePath);
    }

    /**
     * Returns the stage that comes after this one, which clearing this stage unlocks.
     *
     * @return the next stage, or {@code null} after the last stage
     */
    public StageId next() {
        StageId[] all = values();
        return ordinal() + 1 < all.length ? all[ordinal() + 1] : null;
    }
}
