package animetd.logic;

import animetd.data.StageData;
import animetd.data.StageId;
import animetd.data.StageLoader;
import animetd.entity.Unit;
import animetd.entity.UnitPath;
import animetd.entity.UnitType;
import animetd.util.Constants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plays whole stages from start to end, calling {@code update(0.1)} like a game at 10 FPS.
 * These tests check that all parts of steps 1 to 3 work together.
 */
class FullStageTest {

    private static final double DT = 0.1;
    private static final double MAX_SECONDS = 1500;

    /** Road along row 1 then down column 10 then along row 5 (as in the GridMap test). */
    private static final String SMALL_STAGE = """
            { "startMoney": 300,
              "path": [[0, 96], [640, 96], [640, 352], [1280, 352]],
              "waves": [
                { "groups": [ { "type": "NORMAL", "count": 5, "interval": 1.5 } ] },
                { "groups": [ { "type": "NORMAL", "count": 4, "interval": 1.2 },
                              { "type": "FLYING", "count": 2, "interval": 1.0, "delay": 3 } ] }
              ] }
            """;

    /** Runs the stage until it is won or lost, skipping breaks. Returns the seconds played. */
    private static double playToEnd(GameState state, Runnable everyFrame) {
        double t = 0;
        while (state.getStatus() == GameStatus.RUNNING && t < MAX_SECONDS) {
            state.startNextWave();
            everyFrame.run();
            state.update(DT);
            t += DT;
        }
        return t;
    }

    @Test
    @DisplayName("Small stage, Mage + Archer by the corner: WON with full base HP and more money")
    void smallStageWon() {
        GameState state = new GameState(StageLoader.fromJson(SMALL_STAGE));
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.MAGE, 9, 2));     // 300 - 180
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.ARCHER, 11, 3));  // 120 - 120
        assertEquals(0, state.getMoney());

        playToEnd(state, () -> { });

        assertEquals(GameStatus.WON, state.getStatus());
        assertEquals(Constants.MAX_BASE_HP, state.getBaseHp());
        assertEquals(9 * 10 + 2 * 15, state.getMoney());   // 9 NORMAL + 2 FLYING rewards
        assertTrue(state.getEnemies().isEmpty());
    }

    @Test
    @DisplayName("Small stage with no units: every enemy reaches the base, LOST is not reached")
    void smallStageNoUnits() {
        GameState state = new GameState(StageLoader.fromJson(SMALL_STAGE));
        playToEnd(state, () -> { });
        // 11 enemies x 1 damage = 11 < 20, so the base survives and the stage is won
        // by "surviving": the waves are over and the map is empty.
        assertEquals(Constants.MAX_BASE_HP - 11, state.getBaseHp());
        assertEquals(GameStatus.WON, state.getStatus());
        assertEquals(300, state.getMoney());
    }

    @Test
    @DisplayName("stage1.json with no units: the base falls and the stage is LOST")
    void stageOneLost() {
        GameState state = new GameState(StageLoader.load("/data/stage1.json"));
        playToEnd(state, () -> { });
        assertEquals(GameStatus.LOST, state.getStatus());
        assertEquals(0, state.getBaseHp());
        int wave = state.getCurrentWave();
        state.update(DT);
        assertEquals(wave, state.getCurrentWave());   // nothing moves after the end
    }

    @Test
    @DisplayName("stage1.json can be won: a simple bot buys and upgrades units beside the road")
    void stageOneWonByBot() {
        StageData data = StageLoader.load("/data/stage1.json");
        GameState state = new GameState(data);
        List<int[]> spots = tilesBesideRoad(state);
        UnitType[] buyOrder = {UnitType.MAGE, UnitType.ARCHER, UnitType.SWORDSMAN};
        int[] next = {0};

        double seconds = playToEnd(state, () -> {
            // Buy a unit on the next free spot when possible, otherwise upgrade the cheapest.
            if (next[0] < spots.size()) {
                int[] spot = spots.get(next[0]);
                UnitType type = typeForSpot(state, spot, buyOrder[next[0] % buyOrder.length]);
                PlaceResult result = type == null ? PlaceResult.WRONG_ZONE
                        : state.placeUnit(type, spot[0], spot[1]);
                if (result != PlaceResult.NOT_ENOUGH_MONEY) {
                    next[0]++;   // placed, or nobody fits here: move on to the next spot
                }
            }
            // Keep enough money for the next unit, so cheap upgrades do not starve buying.
            int reserve = next[0] < spots.size() ? buyOrder[next[0] % buyOrder.length].getCost() : 0;
            for (Unit u : state.getUnits()) {
                if (state.getMoney() - u.getUpgradeCost() >= reserve) {
                    state.upgradeUnit(u);
                }
            }
        });

        assertEquals(GameStatus.WON, state.getStatus(),
                "base HP " + state.getBaseHp() + ", wave " + state.getCurrentWave()
                        + ", " + state.getUnits().size() + " units after " + seconds + " s");
        assertTrue(state.getBaseHp() > 0);
    }

    @ParameterizedTest
    @EnumSource(StageId.class)
    @DisplayName("Every stage is lost when no unit is placed")
    void everyStageLostWithoutUnits(StageId id) {
        GameState state = new GameState(id.load());
        playToEnd(state, () -> { });
        assertEquals(GameStatus.LOST, state.getStatus(), id.name());
    }

    @ParameterizedTest
    @EnumSource(StageId.class)
    @DisplayName("Every stage can be won by a fixed-recipe bot that builds where the roads are densest")
    void everyStageWonByBot(StageId id) {
        GameState state = new GameState(id.load());
        double seconds = playWithBot(state);
        System.out.printf("[bot] %s %s: %s, base HP %d/%d, %d units, %.0f s%n", id, id.getName(),
                state.getStatus(), state.getBaseHp(), state.getMaxBaseHp(),
                state.getUnits().size(), seconds);
        assertEquals(GameStatus.WON, state.getStatus(),
                id + ": base HP " + state.getBaseHp() + ", wave " + state.getCurrentWave());
    }

    /**
     * The bot's recipe, the same for every stage: buy Mage, Archer, Swordsman in turn on the
     * free tile that sees the most road, and upgrade every unit whenever money allows.
     */
    static double playWithBot(GameState state) {
        List<int[]> spots = tilesByRoadNearby(state);
        UnitType[] buyOrder = {UnitType.MAGE, UnitType.ARCHER, UnitType.SWORDSMAN};
        int[] next = {0};
        return playToEnd(state, () -> {
            if (next[0] < spots.size()) {
                int[] spot = spots.get(next[0]);
                UnitType type = typeForSpot(state, spot, buyOrder[next[0] % buyOrder.length]);
                PlaceResult result = type == null ? PlaceResult.WRONG_ZONE
                        : state.placeUnit(type, spot[0], spot[1]);
                if (result != PlaceResult.NOT_ENOUGH_MONEY) {
                    next[0]++;   // placed, or nobody fits here: move on to the next spot
                }
            }
            // Keep enough money for the next unit, so cheap upgrades do not starve buying.
            int reserve = next[0] < spots.size() ? buyOrder[next[0] % buyOrder.length].getCost() : 0;
            for (Unit u : state.getUnits()) {
                if (state.getMoney() - u.getUpgradeCost() >= reserve) {
                    state.upgradeUnit(u);
                }
                state.choosePath(u, UnitPath.POWER);   // free at max stars, false before
            }
        });
    }

    /**
     * Picks what the bot buys for a spot: its usual choice when the spot takes it (or the
     * map has no zones), otherwise the first type of its recipe that the spot's zone
     * takes, like a player who reads the map colours. Returns null for scenery.
     */
    private static UnitType typeForSpot(GameState state, int[] spot, UnitType usual) {
        if (state.canPlace(usual, spot[0], spot[1])) {
            return usual;
        }
        for (UnitType type : new UnitType[] {UnitType.MAGE, UnitType.ARCHER,
                UnitType.SWORDSMAN, UnitType.SUPPORT}) {
            if (state.canPlace(type, spot[0], spot[1])
                    && state.getPlacedCount(type.getLine()) < state.getUnitLimit(type.getLine())) {
                return type;
            }
        }
        return null;
    }

    /** Free tiles next to a road, the ones with the most road tiles within 2 tiles first. */
    private static List<int[]> tilesByRoadNearby(GameState state) {
        boolean[][] road = new boolean[Constants.MAP_ROWS][Constants.MAP_COLS];
        for (int r = 0; r < Constants.MAP_ROWS; r++) {
            for (int c = 0; c < Constants.MAP_COLS; c++) {
                road[r][c] = !state.canPlace(c, r);
            }
        }
        List<int[]> spots = new ArrayList<>();   // {col, row, score}
        for (int r = 0; r < Constants.MAP_ROWS; r++) {
            for (int c = 0; c < Constants.MAP_COLS; c++) {
                if (road[r][c]) {
                    continue;
                }
                int score = 0;
                for (int dr = -2; dr <= 2; dr++) {
                    for (int dc = -2; dc <= 2; dc++) {
                        int rr = r + dr;
                        int cc = c + dc;
                        if (rr >= 0 && rr < Constants.MAP_ROWS && cc >= 0 && cc < Constants.MAP_COLS
                                && road[rr][cc]) {
                            score++;
                        }
                    }
                }
                if (score > 0) {
                    spots.add(new int[] {c, r, score});
                }
            }
        }
        spots.sort(Comparator.comparingInt((int[] s) -> -s[2]).thenComparingInt(s -> -s[0]));
        return spots;
    }

    /** Free tiles that touch the road, in the order the enemies walk past them. */
    private static List<int[]> tilesBesideRoad(GameState state) {
        List<int[]> spots = new ArrayList<>();
        Path path = state.getPath();
        for (double d = 0; d <= path.getLength(); d += Constants.TILE_SIZE / 2.0) {
            double[] p = path.pointAt(d);
            int col = (int) (p[0] / Constants.TILE_SIZE);
            int row = (int) (p[1] / Constants.TILE_SIZE);
            for (int[] n : new int[][] {{col, row - 1}, {col, row + 1}, {col - 1, row}, {col + 1, row}}) {
                boolean seen = spots.stream().anyMatch(s -> s[0] == n[0] && s[1] == n[1]);
                if (!seen && state.canPlace(n[0], n[1])) {
                    spots.add(n);
                }
            }
        }
        return spots;
    }
}
