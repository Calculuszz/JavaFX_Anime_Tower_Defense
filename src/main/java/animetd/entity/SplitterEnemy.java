package animetd.entity;

import animetd.logic.GameState;
import animetd.logic.Path;

/**
 * An enemy that splits into {@value #CHILDREN_PER_SPLIT} faster, smaller enemies on
 * death, up to {@value #MAX_GENERATION} generations of children (7 enemies total).
 *
 * <p>Example numbers for the full chain:</p>
 * <ul>
 *   <li>Generation 0: 100 HP, speed 55, reward 10</li>
 *   <li>Generation 1 (×2): 35 HP, speed 100, reward 4</li>
 *   <li>Generation 2 (×4): 12 HP, speed 100, reward 1 (does not split further)</li>
 * </ul>
 * <p>Total reward for killing all 7 enemies: 10 + 2×4 + 4×1 = 22.</p>
 */
public class SplitterEnemy extends Enemy {

    /** Starting HP of generation 0. */
    public static final int BASE_HP = 100;
    /** Speed of generation 0 in pixels per second. */
    public static final double BASE_SPEED = 55;
    /** Speed of split children (generations 1 and 2) in pixels per second. */
    public static final double CHILD_SPEED = 100;
    /** Flat reduction on physical damage. */
    public static final int ARMOR = 0;
    /** Money for killing generation 0. */
    public static final int BASE_REWARD = 10;
    /** HP the base loses when any generation gets through. */
    public static final int BASE_DAMAGE = 1;
    /** Fraction of parent max HP and reward inherited by each child. */
    public static final double CHILD_RATIO = 0.35;
    /** Number of children spawned per split. */
    public static final int CHILDREN_PER_SPLIT = 2;
    /** Maximum generation index; generation 2 (grandchildren) does not split. */
    public static final int MAX_GENERATION = 2;
    /** Distance in pixels separating spawned siblings along the path. */
    public static final double CHILD_SPACING = 12.0;

    private final int generation;

    /**
     * Creates a generation-0 splitter enemy at the start of the path.
     *
     * @param path the road to walk along
     */
    public SplitterEnemy(Path path) {
        this(path, 0, BASE_HP, BASE_SPEED, BASE_REWARD);
    }

    private SplitterEnemy(Path path, int generation, int hp, double speed, int reward) {
        super(path, spriteFor(generation), hp, speed, ARMOR, reward, BASE_DAMAGE);
        this.generation = generation;
    }

    private static String spriteFor(int generation) {
        return switch (generation) {
            case 0 -> "enemy/splitter";
            case 1 -> "enemy/splitter_small";
            default -> "enemy/splitter_tiny";
        };
    }

    /**
     * Spawns {@value #CHILDREN_PER_SPLIT} children when killed, unless this enemy is
     * already at {@link #MAX_GENERATION}.
     *
     * @param state the running stage
     */
    @Override
    public void onDeath(GameState state) {
        if (generation >= MAX_GENERATION) {
            return;
        }
        int childHp = Math.max(1, (int) Math.round(getMaxHp() * CHILD_RATIO));
        int childReward = Math.max(1, (int) Math.round(getReward() * CHILD_RATIO));
        for (int i = 0; i < CHILDREN_PER_SPLIT; i++) {
            SplitterEnemy child = new SplitterEnemy(
                    getPath(), generation + 1, childHp, CHILD_SPEED, childReward);
            child.setDistanceTravelled(Math.max(0, getDistanceTravelled() - i * CHILD_SPACING));
            state.spawnEnemy(child);
        }
    }

    /**
     * Returns this enemy's generation ({@code 0} = original, {@code 1} = child,
     * {@code 2} = grandchild).
     *
     * @return generation index from {@code 0} to {@value #MAX_GENERATION}
     */
    public int getGeneration() {
        return generation;
    }
}
