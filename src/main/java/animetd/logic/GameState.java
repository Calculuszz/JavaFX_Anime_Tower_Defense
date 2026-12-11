package animetd.logic;

import animetd.data.StageData;
import animetd.data.Team;
import animetd.data.ZoneData;
import animetd.data.ZoneType;
import animetd.entity.Enemy;
import animetd.entity.Projectile;
import animetd.entity.Renderable;
import animetd.entity.SkillUser;
import animetd.entity.TargetMode;
import animetd.entity.Unit;
import animetd.entity.UnitLine;
import animetd.entity.UnitPath;
import animetd.entity.UnitType;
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

    private final List<Path> paths;
    private final Economy economy;
    private final GridMap grid;
    private final WaveManager waveManager;
    private final Team team;
    private final List<Unit> units = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private GameStatus status = GameStatus.RUNNING;
    private int baseHp = Constants.MAX_BASE_HP;
    private double speed = 1.0;

    /**
     * Creates an empty stage: no money, no waves and a straight road. It never ends by
     * itself. Tests use it to set up exact situations, and the GUI can use it before
     * stages are loaded.
     */
    public GameState() {
        this(new StageData("Empty", 0, List.<double[][]>of(EMPTY_STAGE_ROAD), List.of()));
    }

    /**
     * Creates a stage from its data, usually loaded with
     * {@code StageLoader.load("/data/stage1.json")}.
     *
     * @param stage the stage to play
     * @throws IllegalArgumentException if {@code stage} is null or has wrong values
     */
    public GameState(StageData stage) {
        this(stage, new Team());
    }

    /**
     * Creates a stage played with a team: only the team's 4 unit types can be placed.
     *
     * @param stage the stage to play
     * @param team  the team brought in, usually {@code profile.getTeam()}
     * @throws IllegalArgumentException if {@code stage} or {@code team} is null
     */
    public GameState(StageData stage, Team team) {
        this(stage, team, null);
    }

    /**
     * Creates a stage in either campaign mode (when {@code infiniteGenerator == null}) or
     * Infinite Mode (when {@code infiniteGenerator != null}).
     *
     * @param stage             the stage map and starting money
     * @param team              the team brought in
     * @param infiniteGenerator wave generator for Infinite Mode, or {@code null} for campaign
     * @throws IllegalArgumentException if {@code stage} or {@code team} is null
     */
    public GameState(StageData stage, Team team, InfiniteWaveGenerator infiniteGenerator) {
        if (stage == null) {
            throw new IllegalArgumentException("stage must not be null");
        }
        if (team == null) {
            throw new IllegalArgumentException("team must not be null");
        }
        this.team = team.copy();
        List<Path> roads = new ArrayList<>();
        for (double[][] points : stage.paths()) {
            roads.add(new Path(points));
        }
        this.paths = List.copyOf(roads);
        this.economy = new Economy(stage.startMoney());
        this.grid = new GridMap(paths);
        for (ZoneData zone : stage.zones()) {
            grid.addZone(zone);
        }
        this.waveManager = infiniteGenerator != null
                ? new WaveManager(infiniteGenerator, this.paths.size())
                : new WaveManager(stage.waves());
    }

    /**
     * Plays one frame. The order matters:
     * <ol>
     *   <li>the wave timetable sends new enemies,</li>
     *   <li>enemies walk (and the boss summons),</li>
     *   <li>units count down, attack, use ready skills and hand over their arrows,</li>
     *   <li>arrows fly and hit,</li>
     *   <li>clean up: dead enemies pay their reward and run {@code onDeath} (e.g. split),
     *   enemies at the base hurt it,</li>
     *   <li>decide: base HP 0 means lost, all waves cleared means won.</li>
     * </ol>
     * Nothing happens unless the stage is {@link GameStatus#RUNNING}.
     * Everything moves and counts down by {@code deltaSeconds * speed}, so toggling speed
     * between {@code 1.0} and {@code 2.0} speeds up the entire simulation uniformly.
     *
     * @param deltaSeconds seconds since the previous frame
     */
    @Override
    public void update(double deltaSeconds) {
        if (status != GameStatus.RUNNING || deltaSeconds <= 0) {
            return;
        }
        double dt = deltaSeconds * speed;
        // 1. New enemies from the timetable.
        //    Each one gets the HP multiplier of the current wave (see getEnemyHpMultiplier).
        for (SpawnRequest request : waveManager.update(dt, enemies.isEmpty())) {
            Enemy spawned = request.type().create(paths.get(request.pathIndex()));
            double hpMult = getEnemyHpMultiplier();
            if (hpMult > 1.0) {
                spawned.scaleHp(hpMult);
            }
            spawnEnemy(spawned);
        }
        // 2. Enemies. Loop over a copy: the boss's summon adds to the real list meanwhile.
        for (Enemy enemy : new ArrayList<>(enemies)) {
            enemy.update(dt);
            if (!enemy.isDead() && enemy instanceof SkillUser user && user.isSkillReady()) {
                user.useSkill(this);
            }
        }
        // 3. Units. Skills are used automatically when there is something to use them on.
        for (Unit unit : units) {
            unit.update(dt);
            unit.attack(enemies);
            if (unit.wantsToUseSkill(enemies)) {
                unit.useSkill(this);
            }
            projectiles.addAll(unit.drainProjectiles());
        }
        // 4. Arrows.
        for (Projectile projectile : projectiles) {
            projectile.update(dt);
        }
        // 5. and 6.
        cleanUp();
        decideResult();
    }

    /**
     * Switches the game speed between normal ({@code 1.0}) and double ({@code 2.0}).
     */
    public void toggleSpeed() {
        speed = (speed == 1.0) ? 2.0 : 1.0;
    }

    /**
     * Returns the current simulation speed multiplier ({@code 1.0} or {@code 2.0}).
     *
     * @return {@code 1.0} or {@code 2.0}
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Moves a unit to its next target mode: {@code FIRST -> STRONGEST -> CLOSEST -> FIRST}.
     *
     * @param unit a unit placed on this map
     * @return the new mode, for the GUI to show
     * @throws IllegalArgumentException if {@code unit} is null or not on this map
     */
    public TargetMode cycleTargetMode(Unit unit) {
        if (unit == null || !units.contains(unit)) {
            throw new IllegalArgumentException("unit must be placed on this map");
        }
        TargetMode next = switch (unit.getTargetMode()) {
            case FIRST -> TargetMode.STRONGEST;
            case STRONGEST -> TargetMode.CLOSEST;
            case CLOSEST -> TargetMode.FIRST;
        };
        unit.setTargetMode(next);
        return next;
    }

    /**
     * Removes what is finished, then calls {@link Enemy#onDeath(GameState)} for each
     * killed enemy. Collecting killed enemies first avoids {@code ConcurrentModificationException}
     * if {@code onDeath} spawns new enemies (such as {@link animetd.entity.SplitterEnemy}).
     */
    private void cleanUp() {
        List<Enemy> killed = new ArrayList<>();
        Iterator<Enemy> it = enemies.iterator();
        while (it.hasNext()) {
            Enemy enemy = it.next();
            if (enemy.isDead()) {
                economy.earn(enemy.getReward());
                killed.add(enemy);
                it.remove();
            } else if (enemy.reachedEnd()) {
                baseHp = Math.max(0, baseHp - enemy.getBaseDamage());
                it.remove();
            }
        }
        for (Enemy enemy : killed) {
            enemy.onDeath(this);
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
        } else if (!waveManager.isInfinite() && waveManager.getTotalWaves() > 0
                && waveManager.isFinished() && enemies.isEmpty()) {
            status = GameStatus.WON;
        }
    }

    // ----- Player actions (called by the GUI) -----

    /**
     * Buys a unit and places it in the middle of a tile. Every check happens before any
     * money is taken, so a failed attempt never costs the player anything.
     *
     * <pre>
     * placeUnit(ARCHER, 5, 2) with 300 money:
     *   Archers on the map 0 &lt; limit 4      ok
     *   tile is not road and inside the map    ok
     *   tile is RANGED (or map has no zones)   ok
     *   tile is empty                          ok
     *   300 >= 120                             ok
     *   money 300 - 120 = 180, Archer at (352, 160)   OK
     * </pre>
     *
     * @param type which unit to buy
     * @param col  column of the tile
     * @param row  row of the tile
     * @return {@link PlaceResult#OK}, or why the unit could not be placed
     * @throws IllegalArgumentException if {@code type} is null
     */
    public PlaceResult placeUnit(UnitType type, int col, int row) {
        if (type == null) {
            throw new IllegalArgumentException("type must not be null");
        }
        if (!team.contains(type)) {
            return PlaceResult.NOT_IN_TEAM;
        }
        if (getPlacedCount(type.getLine()) >= getUnitLimit(type.getLine())) {
            return PlaceResult.LIMIT_REACHED;
        }
        if (!grid.isInside(col, row) || grid.isRoad(col, row)) {
            return PlaceResult.NOT_BUILDABLE;
        }
        if (!grid.zoneAllows(col, row, type.getLine())) {
            return PlaceResult.WRONG_ZONE;
        }
        if (grid.getUnitAt(col, row) != null) {
            return PlaceResult.OCCUPIED;
        }
        if (!economy.canAfford(type.getCost())) {
            return PlaceResult.NOT_ENOUGH_MONEY;
        }
        economy.spend(type.getCost());
        Unit unit = type.create(GridMap.centerX(col), GridMap.centerY(row));
        units.add(unit);
        grid.occupy(col, row, unit);
        return PlaceResult.OK;
    }

    /**
     * Sells a unit for half of everything spent on it (buying and upgrades) and frees its
     * tile. Example: Archer bought for 120 and upgraded for 120 sells for 120. Arrows it
     * already shot keep flying.
     *
     * @param unit the unit to sell
     * @return {@code true} if sold, {@code false} if the unit is not on this map
     */
    public boolean sellUnit(Unit unit) {
        if (unit == null || !units.contains(unit)) {
            return false;
        }
        economy.earn(unit.getSellValue());
        units.remove(unit);
        grid.release(tileOf(unit.getX()), tileOf(unit.getY()));
        return true;
    }

    /**
     * Upgrades a unit if it is not at max level and the player can pay. Example: a
     * Swordsman (price 100) pays 100, 150, 225, 338 to go from 1 to 5 stars; at 5 stars it
     * cannot be upgraded and picks a path with {@link #choosePath(Unit, UnitPath)} instead.
     *
     * @param unit the unit to upgrade
     * @return {@code true} if upgraded, {@code false} if not on this map, at max level,
     *         or not enough money
     */
    public boolean upgradeUnit(Unit unit) {
        if (unit == null || !units.contains(unit) || !unit.canUpgrade()
                || !economy.canAfford(unit.getUpgradeCost())) {
            return false;
        }
        economy.spend(unit.getUpgradeCost());   // read the cost before upgrade() raises it
        unit.upgrade();
        return true;
    }

    /**
     * Gives a max-level unit its path. Free: no money is checked or spent.
     *
     * @param unit the unit on this map
     * @param path the path to take
     * @return {@code true} if picked, {@code false} if the unit is not on this map, the
     *         path is null, or the unit cannot pick a path (below max level or picked already)
     */
    public boolean choosePath(Unit unit, UnitPath path) {
        if (unit == null || path == null || !units.contains(unit) || !unit.canChoosePath()) {
            return false;
        }
        unit.choosePath(path);
        return true;
    }

    private static int tileOf(double pixels) {
        return (int) Math.floor(pixels / Constants.TILE_SIZE);
    }

    /**
     * Returns whether a unit could be placed on a tile (ignoring money). The GUI uses it
     * to highlight free tiles.
     *
     * @param col column
     * @param row row
     * @return {@code true} if the tile is inside the map, not road, and empty
     */
    public boolean canPlace(int col, int row) {
        return grid.canPlace(col, row);
    }

    /**
     * Returns whether this unit type could be placed on a tile (ignoring money and the
     * unit limit): like {@link #canPlace(int, int)} but also checks the tile's zone. The
     * GUI can use it to colour the hover tile while the player holds a unit.
     *
     * @param type the unit the player wants to place
     * @param col  column
     * @param row  row
     * @return {@code true} if the tile is free and its zone allows the type
     * @throws IllegalArgumentException if {@code type} is null
     */
    public boolean canPlace(UnitType type, int col, int row) {
        if (type == null) {
            throw new IllegalArgumentException("type must not be null");
        }
        return grid.canPlace(col, row) && grid.zoneAllows(col, row, type.getLine());
    }

    /**
     * Returns the placement zone of a tile, so the GUI can colour zones on the map.
     *
     * @param col column
     * @param row row
     * @return {@link ZoneType#MELEE}, {@link ZoneType#RANGED}, or {@code null} for a tile
     *         without a zone (scenery on a stage with zones)
     */
    public ZoneType getZone(int col, int row) {
        return grid.getZone(col, row);
    }

    /**
     * Returns whether this stage uses zones. If it does, tiles without a zone are scenery
     * and the GUI can darken them.
     *
     * @return {@code true} if the stage has at least one zone tile
     */
    public boolean hasZones() {
        return grid.hasZones();
    }

    /**
     * Returns the unit on a tile, so a click on a tile can select a unit.
     *
     * @param col column
     * @param row row
     * @return the unit, or {@code null} if there is none
     */
    public Unit getUnitAt(int col, int row) {
        return grid.getUnitAt(col, row);
    }

    /**
     * Counts the units of one line standing on the map right now. A sold unit is no longer
     * in the list, so selling frees its place. Example: 2 Mages and 1 Archer placed,
     * {@code getPlacedCount(MAGE)} is 2.
     *
     * @param line the line to count
     * @return how many units of that line are placed
     * @throws IllegalArgumentException if {@code line} is null
     */
    public int getPlacedCount(UnitLine line) {
        if (line == null) {
            throw new IllegalArgumentException("line must not be null");
        }
        int count = 0;
        for (Unit unit : units) {
            if (unit.getType().getLine() == line) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns how many units of one line may stand on the map at the same time, so the GUI
     * can show "2/3" on a unit card.
     *
     * @param line the line to ask about
     * @return the limit, for example 3 for {@code MAGE}
     * @throws IllegalArgumentException if {@code line} is null
     */
    public int getUnitLimit(UnitLine line) {
        if (line == null) {
            throw new IllegalArgumentException("line must not be null");
        }
        return line.getMaxCount();
    }

    /**
     * Returns the placed units as a read-only copy.
     *
     * @return an unmodifiable list, never {@code null}
     */
    public List<Unit> getUnits() {
        return Collections.unmodifiableList(new ArrayList<>(units));
    }

    /**
     * Skips the rest of the break so the next wave starts now (the "next wave" button).
     */
    public void startNextWave() {
        waveManager.startNextWave();
    }

    /**
     * Returns the seconds until the next wave, for a countdown on screen.
     *
     * @return seconds left in the break, {@code 0} while a wave is running
     */
    public double getBreakTimeLeft() {
        return waveManager.getBreakTimeLeft();
    }

    /**
     * Pauses the stage. Only a running stage can be paused.
     */
    public void pause() {
        if (status == GameStatus.RUNNING) {
            status = GameStatus.PAUSED;
        }
    }

    /**
     * Resumes a paused stage. A won or lost stage stays over.
     */
    public void resume() {
        if (status == GameStatus.PAUSED) {
            status = GameStatus.RUNNING;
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
     * Returns whether this stage is running in Infinite Mode.
     *
     * @return {@code true} if infinite
     */
    public boolean isInfinite() {
        return waveManager.isInfinite();
    }

    /**
     * Returns how many waves have been fully cleared in this run.
     *
     * @return cleared wave count
     */
    public int getWavesCleared() {
        return waveManager.getWavesCleared();
    }

    /**
     * Returns the first road. Stages with one road only need this one.
     *
     * @return road {@code 0}
     */
    public Path getPath() {
        return paths.get(0);
    }

    /**
     * Returns the unit types that can be placed in this stage, for the GUI's buttons.
     *
     * @return the team's 4 types in line order
     */
    public List<UnitType> getTeamTypes() {
        return team.getTypes();
    }

    /**
     * Returns every road of the stage, so the GUI can draw them all.
     *
     * @return an unmodifiable list with at least one road
     */
    public List<Path> getPaths() {
        return paths;
    }

    /**
     * Returns how much tougher enemies of the current wave are than their base HP.
     * Normal stages use {@link WaveManager#hpMultiplierForWave(int)} (+7% per wave);
     * Infinite Mode keeps its own curve, {@link InfiniteWaveGenerator#hpMultiplierForWave(int)}.
     * The waves and the boss's summon both use it, so every enemy of a wave matches.
     *
     * @return the multiplier, {@code 1.0} or more
     */
    public double getEnemyHpMultiplier() {
        int wave = waveManager.getCurrentWave();
        return waveManager.isInfinite()
                ? InfiniteWaveGenerator.hpMultiplierForWave(wave)
                : WaveManager.hpMultiplierForWave(wave);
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
