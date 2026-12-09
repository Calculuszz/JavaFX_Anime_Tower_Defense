package animetd.data;

import animetd.entity.UnitLine;
import animetd.entity.UnitType;
import animetd.util.Constants;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the player keeps between stages: gems, free gacha pulls, owned units, the team,
 * which stages are cleared, and the best stars of each stage.
 *
 * <p>Rules:</p>
 * <ul>
 *   <li>Stage 1 is always open. A stage opens when the stage before it is cleared.</li>
 *   <li>The first clear pays the stage's full gem reward; a replay pays 20% of it.</li>
 *   <li>Stars come from the base HP left: 20 = 3 stars, 17 to 19 = 2, any other win = 1.
 *       The best stars of a stage never go down.</li>
 *   <li>A new player owns the 4 Common units (starter pack), has them as the team, and
 *       has {@value #STARTING_FREE_PULLS} free gacha pulls.</li>
 * </ul>
 *
 * <pre>
 * new profile                        gems 0, only STAGE_1 open
 * recordClear(STAGE_1, 18)  -> 100   gems 100, 2 stars, STAGE_2 open
 * recordClear(STAGE_1, 20)  -> 20    gems 120, 3 stars (replay pays 20%)
 * recordClear(STAGE_1, 5)   -> 20    gems 140, still 3 stars
 * </pre>
 *
 * <p>It implements {@link Saveable}: {@link #toSaveData()} turns it into plain values
 * and {@link #fromSaveData(Map)} builds it back. Writing the file itself is the job of a
 * save manager (step 5), so this class has no file code and is easy to test.</p>
 */
public class PlayerProfile implements Saveable {

    /** Part of the gem reward paid when a stage is cleared again. */
    public static final double REPLAY_REWARD_RATE = 0.2;
    /** Free gacha pulls a new player gets. */
    public static final int STARTING_FREE_PULLS = 3;

    private int gems;
    private int freePulls = STARTING_FREE_PULLS;
    private int bestInfiniteWave;
    private final Inventory inventory = Inventory.starter();
    private final Team team = new Team();
    private final Set<StageId> cleared = EnumSet.noneOf(StageId.class);
    private final Map<StageId, Integer> bestStars = new EnumMap<>(StageId.class);

    /**
     * Creates a new player: no gems, 3 free pulls, the starter pack as units and team,
     * nothing cleared, only stage 1 open.
     */
    public PlayerProfile() {
        // Fields already start empty.
    }

    /**
     * Returns the stars for a base HP left at the end of a stage.
     *
     * @param baseHp base HP left, from {@code 0} to {@link Constants#MAX_BASE_HP}
     * @return 3 for full HP, 2 for 17 to 19, 1 for any other win, 0 for {@code 0} HP (lost)
     * @throws IllegalArgumentException if {@code baseHp} is out of range
     */
    public static int starsFor(int baseHp) {
        if (baseHp < 0 || baseHp > Constants.MAX_BASE_HP) {
            throw new IllegalArgumentException("baseHp out of range: " + baseHp);
        }
        if (baseHp == Constants.MAX_BASE_HP) {
            return 3;
        } else if (baseHp >= 17) {
            return 2;
        } else if (baseHp > 0) {
            return 1;
        }
        return 0;
    }

    /**
     * Returns whether the player may play a stage.
     *
     * @param stage the stage
     * @return {@code true} for stage 1, or when the stage before it is cleared
     * @throws IllegalArgumentException if {@code stage} is null
     */
    public boolean isUnlocked(StageId stage) {
        requireStage(stage);
        if (stage.ordinal() == 0) {
            return true;
        }
        return cleared.contains(StageId.values()[stage.ordinal() - 1]);
    }

    /**
     * Records a won stage: pays gems, keeps the best stars and opens the next stage.
     *
     * @param stage  the stage that was won
     * @param baseHp base HP left, from {@code 1} to {@link Constants#MAX_BASE_HP}
     * @return the gems paid for this clear
     * @throws IllegalArgumentException if {@code stage} is null or {@code baseHp} is not a win
     * @throws IllegalStateException    if the stage is still locked
     */
    public int recordClear(StageId stage, int baseHp) {
        requireStage(stage);
        if (baseHp < 1 || baseHp > Constants.MAX_BASE_HP) {
            throw new IllegalArgumentException("a win needs base HP 1 to "
                    + Constants.MAX_BASE_HP + ": " + baseHp);
        }
        if (!isUnlocked(stage)) {
            throw new IllegalStateException(stage + " is locked");
        }
        // Check everything first, change state last.
        boolean firstClear = !cleared.contains(stage);
        int reward = firstClear
                ? stage.getGemReward()
                : (int) Math.round(stage.getGemReward() * REPLAY_REWARD_RATE);
        gems += reward;
        cleared.add(stage);
        bestStars.merge(stage, starsFor(baseHp), Math::max);
        return reward;
    }

    /**
     * Takes gems, for the gacha. Package-private: only classes of this package (such as
     * {@link GachaPool}) may spend gems, so the GUI cannot change them by mistake.
     *
     * @param amount gems to take, {@code 0} or greater
     * @throws IllegalArgumentException if {@code amount} is negative
     * @throws IllegalStateException    if the player does not have that many gems
     */
    void spendGems(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative: " + amount);
        }
        if (amount > gems) {
            throw new IllegalStateException("not enough gems: have " + gems + ", need " + amount);
        }
        gems -= amount;
    }

    /**
     * Adds gems, for example a duplicate refund. Package-private like {@link #spendGems}.
     *
     * @param amount gems to add, {@code 0} or greater
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    void addGems(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative: " + amount);
        }
        gems += amount;
    }

    /**
     * Uses one free pull.
     *
     * @throws IllegalStateException if none is left
     */
    void useFreePull() {
        if (freePulls <= 0) {
            throw new IllegalStateException("no free pulls left");
        }
        freePulls--;
    }

    /**
     * Returns the free gacha pulls left.
     *
     * @return free pulls, never negative
     */
    public int getFreePulls() {
        return freePulls;
    }

    /**
     * Returns the owned units. The gacha adds to it.
     *
     * @return the inventory (the real one, not a copy)
     */
    public Inventory getInventory() {
        return inventory;
    }

    /**
     * Returns the team. Change it with {@link #setTeamMember(UnitLine, UnitType)}, which
     * checks the rules.
     *
     * @return a copy of the team, safe to give to a {@code GameState}
     */
    public Team getTeam() {
        return team.copy();
    }

    /**
     * Puts an owned type into its line's team slot.
     *
     * @param slot the slot
     * @param type the type
     * @throws IllegalArgumentException if the type is from another line or not owned
     */
    public void setTeamMember(UnitLine slot, UnitType type) {
        team.set(slot, type, inventory);
    }

    /**
     * Returns the player's gems.
     *
     * @return gems, never negative
     */
    public int getGems() {
        return gems;
    }

    /**
     * Returns whether a stage has been cleared at least once.
     *
     * @param stage the stage
     * @return {@code true} if cleared
     */
    public boolean isCleared(StageId stage) {
        requireStage(stage);
        return cleared.contains(stage);
    }

    /**
     * Returns the best stars ever reached on a stage.
     *
     * @param stage the stage
     * @return 0 if never cleared, otherwise 1 to 3
     */
    public int getBestStars(StageId stage) {
        requireStage(stage);
        return bestStars.getOrDefault(stage, 0);
    }

    /**
     * Returns the player's highest wave cleared in Infinite Mode.
     *
     * @return best infinite wave ({@code 0} if never cleared a wave)
     */
    public int getBestInfiniteWave() {
        return bestInfiniteWave;
    }

    /**
     * Records a completed Infinite Mode run: updates the best wave record and awards Gems
     * based on waves cleared.
     *
     * @param wavesCleared number of waves cleared ({@code >= 0})
     * @return gems earned from this run
     * @throws IllegalArgumentException if {@code wavesCleared < 0}
     */
    public int recordInfiniteRun(int wavesCleared) {
        if (wavesCleared < 0) {
            throw new IllegalArgumentException("wavesCleared must not be negative: " + wavesCleared);
        }
        if (wavesCleared > bestInfiniteWave) {
            bestInfiniteWave = wavesCleared;
        }
        int reward = animetd.logic.InfiniteWaveGenerator.gemRewardForWavesCleared(wavesCleared);
        gems += reward;
        return reward;
    }

    /**
     * Returns the profile as plain values:
     * <pre>
     * {"gems": 120, "cleared": ["STAGE_1"], "stars": {"STAGE_1": 3}, "freePulls": 0,
     *  "inventory": ["SWORDSMAN", ..., "KNIGHT"],
     *  "team": {"SWORDSMAN": "KNIGHT", "ARCHER": "ARCHER", ...}}
     * </pre>
     *
     * @return a new map
     */
    @Override
    public Map<String, Object> toSaveData() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("gems", gems);
        List<String> clearedNames = new ArrayList<>();
        for (StageId id : cleared) {
            clearedNames.add(id.name());
        }
        data.put("cleared", clearedNames);
        Map<String, Object> stars = new LinkedHashMap<>();
        for (Map.Entry<StageId, Integer> e : bestStars.entrySet()) {
            stars.put(e.getKey().name(), e.getValue());
        }
        data.put("stars", stars);
        data.put("freePulls", freePulls);
        data.put("bestInfiniteWave", bestInfiniteWave);
        List<String> owned = new ArrayList<>();
        for (UnitType type : inventory.getOwned()) {
            owned.add(type.name());
        }
        data.put("inventory", owned);
        Map<String, Object> slots = new LinkedHashMap<>();
        for (UnitLine line : UnitLine.values()) {
            slots.put(line.name(), team.get(line).name());
        }
        data.put("team", slots);
        return data;
    }

    /**
     * Builds a profile back from {@link #toSaveData()}. Numbers may come back as any
     * {@link Number} (a JSON library reads 120 as 120.0), so they are read with
     * {@code intValue()}. A save from before the gacha (no {@code "freePulls"},
     * {@code "inventory"} or {@code "team"}) gets the new-player defaults for them.
     *
     * @param data the saved values
     * @return the profile
     * @throws IllegalArgumentException if {@code data} is null or has wrong values
     */
    public static PlayerProfile fromSaveData(Map<String, Object> data) {
        if (data == null) {
            throw new IllegalArgumentException("data must not be null");
        }
        PlayerProfile profile = new PlayerProfile();
        try {
            int gems = ((Number) data.getOrDefault("gems", 0)).intValue();
            if (gems < 0) {
                throw new IllegalArgumentException("gems must not be negative: " + gems);
            }
            profile.gems = gems;
            for (Object name : (List<?>) data.getOrDefault("cleared", List.of())) {
                profile.cleared.add(StageId.valueOf((String) name));
            }
            for (Map.Entry<?, ?> e : ((Map<?, ?>) data.getOrDefault("stars", Map.of())).entrySet()) {
                int stars = ((Number) e.getValue()).intValue();
                if (stars < 0 || stars > 3) {
                    throw new IllegalArgumentException("stars must be 0 to 3: " + stars);
                }
                profile.bestStars.put(StageId.valueOf((String) e.getKey()), stars);
            }
            int free = ((Number) data.getOrDefault("freePulls", STARTING_FREE_PULLS)).intValue();
            if (free < 0) {
                throw new IllegalArgumentException("freePulls must not be negative: " + free);
            }
            profile.freePulls = free;
            int bestInf = ((Number) data.getOrDefault("bestInfiniteWave", 0)).intValue();
            if (bestInf < 0) {
                throw new IllegalArgumentException("bestInfiniteWave must not be negative: " + bestInf);
            }
            profile.bestInfiniteWave = bestInf;
            for (Object name : (List<?>) data.getOrDefault("inventory", List.of())) {
                profile.inventory.add(UnitType.valueOf((String) name));
            }
            for (Map.Entry<?, ?> e : ((Map<?, ?>) data.getOrDefault("team", Map.of())).entrySet()) {
                // set() checks the line and that the type is owned.
                profile.team.set(UnitLine.valueOf((String) e.getKey()),
                        UnitType.valueOf((String) e.getValue()), profile.inventory);
            }
        } catch (ClassCastException | NullPointerException e) {
            // valueOf throws IllegalArgumentException itself for an unknown stage name.
            throw new IllegalArgumentException("save data is broken: " + e.getMessage(), e);
        }
        return profile;
    }

    private static void requireStage(StageId stage) {
        if (stage == null) {
            throw new IllegalArgumentException("stage must not be null");
        }
    }
}
