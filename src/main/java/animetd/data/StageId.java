package animetd.data;

/**
 * The 8 campaign stages of the game, in sequential play order.
 *
 * <p>Stage 1 is unlocked from the start; clearing stage N unlocks stage N + 1. Any
 * unlocked stage can also be played in Infinite Mode.</p>
 */
public enum StageId {
    /** Stage 1: sunlit forest meadow, 1 winding road. */
    STAGE_1("Forest Road", "/data/stage1.json", 100),
    /** Stage 2: sakura shrine bridge, 1 sharp-turn road. */
    STAGE_2("Sakura Shrine", "/data/stage2.json", 120),
    /** Stage 3: sunset sandstone canyon, 2 converging roads. */
    STAGE_3("Snake Valley", "/data/stage3.json", 150),
    /** Stage 4: sunken ancient temple, 2 crossing roads. */
    STAGE_4("Sunken Ruins", "/data/stage4.json", 180),
    /** Stage 5: snowbound mountain pass, 2 parallel roads. */
    STAGE_5("Frozen Pass", "/data/stage5.json", 220),
    /** Stage 6: floating cloud fortress, 3 aerial-heavy roads. */
    STAGE_6("Sky Citadel", "/data/stage6.json", 260),
    /** Stage 7: volcanic magma foundry, 3 aggressive roads. */
    STAGE_7("Magma Forge", "/data/stage7.json", 300),
    /** Stage 8: obsidian demon fortress, 3 roads and 3 bosses on wave 10. */
    STAGE_8("Demon Gate", "/data/stage8.json", 400);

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
     * @return stage display name
     */
    public String getName() {
        return displayName;
    }

    /**
     * Returns the 1-based stage number.
     *
     * @return {@code ordinal() + 1}
     */
    public int getNumber() {
        return ordinal() + 1;
    }

    /**
     * Returns the gems paid the first time this stage is cleared.
     *
     * @return first-clear gem reward
     */
    public int getGemReward() {
        return gemReward;
    }

    /**
     * Returns the classpath resource path of this stage's JSON file.
     *
     * @return for example {@code "/data/stage2.json"}
     */
    public String getResourcePath() {
        return resourcePath;
    }

    /**
     * Reads and validates this stage's JSON file.
     *
     * @return loaded stage data
     * @throws IllegalArgumentException if the file is missing or invalid
     */
    public StageData load() {
        return StageLoader.load(resourcePath);
    }

    /**
     * Returns the next stage in sequence, or {@code null} after the final stage.
     *
     * @return the next stage, or {@code null}
     */
    public StageId next() {
        StageId[] all = values();
        return ordinal() + 1 < all.length ? all[ordinal() + 1] : null;
    }
}
