package animetd.logic;

import animetd.data.StageData;
import animetd.entity.Enemy;
import animetd.entity.EnemyType;
import animetd.entity.Projectile;
import animetd.entity.Renderable;
import animetd.entity.SkillUser;
import animetd.entity.Unit;
import animetd.util.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * The real state of one stage being played: the "director" of the game.
 *
 * <p>It does not do every job itself. It owns helpers that each have one job
 * (single responsibility) and tells them what to do each frame:</p>
 * <ul>
 *   <li>{@link Economy}: the money,</li>
 *   <li>{@link GridMap}: which tiles are road and which unit stands where,</li>
 *   <li>{@link WaveManager}: when to send which enemies.</li>
 * </ul>
 *
 * <p>Why it implements {@link GameStateView}: the GUI is written against that interface
 * and currently uses {@code FakeGameState}. Because this class implements the same
 * interface, the GUI can switch to it by changing one {@code new} expression.</p>
 */
public class GameState implements GameStateView {

    /** Road of the empty stage made by {@link #GameState()}: straight across row 4. */
    private static final double[][] EMPTY_STAGE_ROAD = {
        {0, GridMap.centerY(4)}, {Constants.MAP_WIDTH, GridMap.centerY(4)}
    };

    private final Path path;
    private final Economy economy;
    private final GridMap grid;
    private final WaveManager waveManager;
    private final List<Unit> units = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private GameStatus status = GameStatus.RUNNING;
    private int baseHp = Constants.MAX_BASE_HP;

    /**
     * Creates an empty stage: no money, no waves and a straight road. It never ends by
     * itself. Tests use it to set up exact situations, and the GUI can use it before
     * stages are loaded.
     */
    public GameState() {
        this(new StageData(0, EMPTY_STAGE_ROAD, List.of()));
    }

    /**
     * Creates a stage from its data, usually loaded with
     * {@code StageLoader.load("/data/stage1.json")}.
     *
     * @param stage the stage to play
     * @throws IllegalArgumentException if {@code stage} is null or has wrong values
     */
    public GameState(StageData stage) {
        if (stage == null) {
            throw new IllegalArgumentException("stage must not be null");
        }
        this.path = new Path(stage.path());
        this.economy = new Economy(stage.startMoney());
        this.grid = new GridMap(path);
        this.waveManager = new WaveManager(stage.waves());
    }

    /**
     * Plays one frame. The order matters:
     * <ol>
     *   <li>the wave timetable sends new enemies,</li>
     *   <li>enemies walk (and the boss summons),</li>
     *   <li>units count down, attack, use ready skills and hand over their arrows,</li>
     *   <li>arrows fly and hit,</li>
     *   <li>clean up: dead enemies pay their reward, enemies at the base hurt it,</li>
     *   <li>decide: base HP 0 means lost, all waves cleared means won.</li>
     * </ol>
     * Nothing happens unless the stage is {@link GameStatus#RUNNING}.
     *
     * @param deltaSeconds seconds since the previous frame
     */
    @Override
    public void update(double deltaSeconds) {
        if (status != GameStatus.RUNNING || deltaSeconds <= 0) {
            return;
        }
        // 1. New enemies from the timetable.
        for (EnemyType type : waveManager.update(deltaSeconds, enemies.isEmpty())) {
            spawnEnemy(type.create(path));
        }
        // 2. Enemies. Loop over a copy: the boss's summon adds to the real list meanwhile.
        for (Enemy enemy : new ArrayList<>(enemies)) {
            enemy.update(deltaSeconds);
            if (!enemy.isDead() && enemy instanceof SkillUser user && user.isSkillReady()) {
                user.useSkill(this);
            }
        }
        // 3. Units. Skills are used automatically when there is something to use them on.
        for (Unit unit : units) {
            unit.update(deltaSeconds);
            unit.attack(enemies);
            if (unit.wantsToUseSkill(enemies)) {
                unit.useSkill(this);
            }
            projectiles.addAll(unit.drainProjectiles());
        }
        // 4. Arrows.
        for (Projectile projectile : projectiles) {
            projectile.update(deltaSeconds);
        }
        // 5. and 6.
        cleanUp();
        decideResult();
    }

    /**
     * Removes what is finished. Done after all loops, because removing from a list while
     * looping over it throws {@code ConcurrentModificationException}.
     */
    private void cleanUp() {
        Iterator<Enemy> it = enemies.iterator();
        while (it.hasNext()) {
            Enemy enemy = it.next();
            if (enemy.isDead()) {
                economy.earn(enemy.getReward());
                it.remove();
            } else if (enemy.reachedEnd()) {
                baseHp = Math.max(0, baseHp - enemy.getBaseDamage());
                it.remove();
            }
        }
        projectiles.removeIf(Projectile::isFinished);
    }

    /**
     * Ends the stage when it is lost or won. Lost is checked first: if the last enemy
     * reaches the base and takes its last HP, the player lost, even though the waves
     * are over.
     */
    private void decideResult() {
        if (baseHp == 0) {
            status = GameStatus.LOST;
        } else if (waveManager.getTotalWaves() > 0 && waveManager.isFinished()
                && enemies.isEmpty()) {
            status = GameStatus.WON;
        }
    }

    @Override
    public GameStatus getStatus() {
        return status;
    }

    @Override
    public int getMoney() {
        return economy.getMoney();
    }

    @Override
    public int getBaseHp() {
        return baseHp;
    }

    @Override
    public int getMaxBaseHp() {
        return Constants.MAX_BASE_HP;
    }

    @Override
    public int getCurrentWave() {
        return waveManager.getCurrentWave();
    }

    @Override
    public int getTotalWaves() {
        return waveManager.getTotalWaves();
    }

    /**
     * Returns the road, so the GUI can draw it.
     *
     * @return the road enemies walk on
     */
    public Path getPath() {
        return path;
    }

    /**
     * Adds an enemy to the map. Used by the waves and by the boss's summon skill.
     *
     * @param enemy the enemy to add
     * @throws IllegalArgumentException if {@code enemy} is null
     */
    public void spawnEnemy(Enemy enemy) {
        if (enemy == null) {
            throw new IllegalArgumentException("enemy must not be null");
        }
        enemies.add(enemy);
    }

    /**
     * Returns the enemies on the map as a read-only copy. Units use this to find targets.
     *
     * @return an unmodifiable list, never {@code null}
     */
    public List<Enemy> getEnemies() {
        return Collections.unmodifiableList(new ArrayList<>(enemies));
    }

    /**
     * Returns the arrows in flight as a read-only copy.
     *
     * @return an unmodifiable list, never {@code null}
     */
    public List<Projectile> getProjectiles() {
        return Collections.unmodifiableList(new ArrayList<>(projectiles));
    }

    /**
     * Gives the player money, for example from the support unit's skill.
     *
     * @param amount money to add, {@code 0} or greater
     * @throws IllegalArgumentException if {@code amount} is negative
     */
    public void addMoney(int amount) {
        economy.earn(amount);
    }

    /**
     * Returns everything to draw: units, then enemies, then arrows, so arrows are drawn
     * on top. It is a read-only copy, so the GUI cannot add or remove objects by mistake.
     *
     * @return an unmodifiable list, never {@code null}
     */
    @Override
    public List<Renderable> getRenderables() {
        List<Renderable> all = new ArrayList<>(units);
        all.addAll(enemies);
        all.addAll(projectiles);
        return Collections.unmodifiableList(all);
    }
}
