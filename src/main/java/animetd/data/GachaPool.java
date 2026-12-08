package animetd.data;

import animetd.entity.Rarity;
import animetd.entity.UnitLine;
import animetd.entity.UnitType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * The gacha: spends gems (or a free pull) and gives a random unit type.
 *
 * <p>A pull is two random steps:</p>
 * <pre>
 * 1. rarity from one number r in [0, 1):
 *      r &lt; 0.75  COMMON     (75%)
 *      r &lt; 0.95  RARE       (20%)
 *      r &lt; 0.99  LEGENDARY  ( 4%)
 *      else      MYTHIC     ( 1%)
 * 2. line: each of the 4 lines with the same chance (25%)
 * </pre>
 * <p>Example: r = 0.97 and line index 2 gives LEGENDARY + MAGE = Archmage.</p>
 *
 * <p>Prices: one pull {@value #PULL_COST} gems, ten pulls {@value #TEN_PULL_COST} gems
 * (one pull free). A new player has {@value PlayerProfile#STARTING_FREE_PULLS} free pulls,
 * used by single pulls before gems. A duplicate gives {@value #DUPLICATE_REFUND} gems back.</p>
 *
 * <p>Why the random generator is passed in: tests give a fixed one, so they can check
 * exact results ("this pull is a Mythic") and the rates over many pulls, the same way
 * {@code HealerEnemy} is tested.</p>
 */
public class GachaPool {

    /** Gems for one pull. */
    public static final int PULL_COST = 50;
    /** Gems for ten pulls. */
    public static final int TEN_PULL_COST = 450;
    /** Gems given back when the pulled type is already owned. */
    public static final int DUPLICATE_REFUND = 25;
    /** Chance of COMMON. */
    public static final double COMMON_RATE = 0.75;
    /** Chance of RARE. */
    public static final double RARE_RATE = 0.20;
    /** Chance of LEGENDARY. */
    public static final double LEGENDARY_RATE = 0.04;
    /** Chance of MYTHIC. */
    public static final double MYTHIC_RATE = 0.01;

    private final RandomGenerator random;

    /**
     * Creates a gacha with a normal random generator.
     */
    public GachaPool() {
        this(new Random());
    }

    /**
     * Creates a gacha with the given random generator, for tests.
     *
     * @param random source of random numbers
     * @throws IllegalArgumentException if {@code random} is null
     */
    public GachaPool(RandomGenerator random) {
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.random = random;
    }

    /**
     * Picks a rarity from a number in {@code [0, 1)} using the rates above.
     *
     * @param r a number from {@code 0} (inclusive) to {@code 1} (exclusive)
     * @return the rarity
     */
    public static Rarity rarityFor(double r) {
        if (r < COMMON_RATE) {
            return Rarity.COMMON;
        } else if (r < COMMON_RATE + RARE_RATE) {
            return Rarity.RARE;
        } else if (r < COMMON_RATE + RARE_RATE + LEGENDARY_RATE) {
            return Rarity.LEGENDARY;
        }
        return Rarity.MYTHIC;
    }

    /**
     * Draws a random type without paying or changing anything.
     *
     * @return the type
     */
    public UnitType roll() {
        Rarity rarity = rarityFor(random.nextDouble());
        UnitLine line = UnitLine.values()[random.nextInt(UnitLine.values().length)];
        return UnitType.of(line, rarity);
    }

    /**
     * Returns whether the player can do one pull: a free pull left or enough gems.
     *
     * @param profile the player
     * @return {@code true} if {@link #pull(PlayerProfile)} would work
     */
    public boolean canPull(PlayerProfile profile) {
        return profile.getFreePulls() > 0 || profile.getGems() >= PULL_COST;
    }

    /**
     * Returns whether the player has gems for ten pulls.
     *
     * @param profile the player
     * @return {@code true} if {@link #pullTen(PlayerProfile)} would work
     */
    public boolean canPullTen(PlayerProfile profile) {
        return profile.getGems() >= TEN_PULL_COST;
    }

    /**
     * Does one pull: uses a free pull if there is one, otherwise pays
     * {@value #PULL_COST} gems. The type goes into the inventory, or gives
     * {@value #DUPLICATE_REFUND} gems back if it is already owned.
     *
     * @param profile the player
     * @return what was pulled
     * @throws IllegalArgumentException if {@code profile} is null
     * @throws IllegalStateException    if there is no free pull and not enough gems;
     *                                  check {@link #canPull(PlayerProfile)} first
     */
    public PullResult pull(PlayerProfile profile) {
        requireProfile(profile);
        if (!canPull(profile)) {
            throw new IllegalStateException("not enough gems for a pull: " + profile.getGems());
        }
        boolean free = profile.getFreePulls() > 0;
        if (free) {
            profile.useFreePull();
        } else {
            profile.spendGems(PULL_COST);
        }
        return give(profile, roll(), free);
    }

    /**
     * Does ten pulls for {@value #TEN_PULL_COST} gems. Free pulls are not used.
     *
     * @param profile the player
     * @return the ten results in order
     * @throws IllegalArgumentException if {@code profile} is null
     * @throws IllegalStateException    if there are not enough gems
     */
    public List<PullResult> pullTen(PlayerProfile profile) {
        requireProfile(profile);
        if (!canPullTen(profile)) {
            throw new IllegalStateException("not enough gems for 10 pulls: " + profile.getGems());
        }
        profile.spendGems(TEN_PULL_COST);
        List<PullResult> results = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            results.add(give(profile, roll(), false));
        }
        return results;
    }

    private static PullResult give(PlayerProfile profile, UnitType type, boolean free) {
        boolean isNew = profile.getInventory().add(type);
        if (isNew) {
            return new PullResult(type, false, 0, free);
        }
        profile.addGems(DUPLICATE_REFUND);
        return new PullResult(type, true, DUPLICATE_REFUND, free);
    }

    private static void requireProfile(PlayerProfile profile) {
        if (profile == null) {
            throw new IllegalArgumentException("profile must not be null");
        }
    }
}
