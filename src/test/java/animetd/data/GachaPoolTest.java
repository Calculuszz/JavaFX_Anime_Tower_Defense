package animetd.data;

import animetd.entity.Rarity;
import animetd.entity.UnitType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests gacha rates, prices, free pulls and duplicate refunds with fixed random numbers.
 */
class GachaPoolTest {

    /** Gives the same rarity number and line index every time. */
    private static final class FixedRandom implements RandomGenerator {
        private double value;
        private int line;

        private FixedRandom(double value, int line) {
            this.value = value;
            this.line = line;
        }

        @Override
        public long nextLong() {
            return 0L;
        }

        @Override
        public double nextDouble() {
            return value;
        }

        @Override
        public int nextInt(int bound) {
            return line;
        }
    }

    /** A profile with the free pulls used up and the given gems. */
    private static PlayerProfile withGems(int gems) {
        PlayerProfile p = new PlayerProfile();
        while (p.getFreePulls() > 0) {
            p.useFreePull();
        }
        p.addGems(gems);
        return p;
    }

    @Test
    @DisplayName("Rarity borders: 0.74 COMMON, 0.75 RARE, 0.95 LEGENDARY, 0.99 MYTHIC")
    void rarityBorders() {
        assertEquals(Rarity.COMMON, GachaPool.rarityFor(0.0));
        assertEquals(Rarity.COMMON, GachaPool.rarityFor(0.7499));
        assertEquals(Rarity.RARE, GachaPool.rarityFor(0.75));
        assertEquals(Rarity.RARE, GachaPool.rarityFor(0.9499));
        assertEquals(Rarity.LEGENDARY, GachaPool.rarityFor(0.95));
        assertEquals(Rarity.MYTHIC, GachaPool.rarityFor(0.99));
        assertEquals(Rarity.MYTHIC, GachaPool.rarityFor(0.999999));
    }

    @Test
    @DisplayName("Over 10,000 seeded pulls the rates are close to 75 / 20 / 4 / 1 and lines to 25% each")
    void ratesOverManyPulls() {
        GachaPool pool = new GachaPool(new Random(42));
        Map<Rarity, Integer> counts = new EnumMap<>(Rarity.class);
        int[] lines = new int[4];
        int n = 10_000;
        for (int i = 0; i < n; i++) {
            UnitType t = pool.roll();
            counts.merge(t.getRarity(), 1, Integer::sum);
            lines[t.getLine().ordinal()]++;
        }
        assertEquals(0.75, counts.get(Rarity.COMMON) / (double) n, 0.02);
        assertEquals(0.20, counts.get(Rarity.RARE) / (double) n, 0.02);
        assertEquals(0.04, counts.get(Rarity.LEGENDARY) / (double) n, 0.01);
        assertEquals(0.01, counts.get(Rarity.MYTHIC) / (double) n, 0.005);
        for (int c : lines) {
            assertEquals(0.25, c / (double) n, 0.02);
        }
    }

    @Test
    @DisplayName("A new player has 3 free pulls; they are used before gems")
    void threeFreePulls() {
        PlayerProfile p = new PlayerProfile();
        GachaPool pool = new GachaPool(new FixedRandom(0.99, 2));   // Void Sage
        assertEquals(3, p.getFreePulls());
        PullResult first = pool.pull(p);
        assertTrue(first.free());
        assertEquals(UnitType.VOID_SAGE, first.type());
        assertFalse(first.duplicate());
        assertTrue(p.getInventory().owns(UnitType.VOID_SAGE));
        pool.pull(p);
        pool.pull(p);
        assertEquals(0, p.getFreePulls());
        assertEquals(2 * GachaPool.DUPLICATE_REFUND, p.getGems());   // pulls 2 and 3 were duplicates
    }

    @Test
    @DisplayName("A paid pull costs 50 gems; a duplicate refunds 25")
    void paidPullAndDuplicate() {
        PlayerProfile p = withGems(100);
        GachaPool pool = new GachaPool(new FixedRandom(0.8, 0));   // Knight
        PullResult a = pool.pull(p);
        assertEquals(UnitType.KNIGHT, a.type());
        assertFalse(a.free());
        assertFalse(a.duplicate());
        assertEquals(50, p.getGems());
        PullResult b = pool.pull(p);
        assertTrue(b.duplicate());
        assertEquals(GachaPool.DUPLICATE_REFUND, b.gemsRefunded());
        assertEquals(25, p.getGems());
        assertEquals(5, p.getInventory().size());

        PlayerProfile poor = withGems(49);
        assertFalse(pool.canPull(poor));
        assertThrows(IllegalStateException.class, () -> pool.pull(poor));
        assertEquals(49, poor.getGems());
    }

    @Test
    @DisplayName("Pulling a Common that the starter pack already has is a duplicate")
    void starterDuplicate() {
        PlayerProfile p = withGems(50);
        PullResult r = new GachaPool(new FixedRandom(0.1, 1)).pull(p);   // Archer
        assertEquals(UnitType.ARCHER, r.type());
        assertTrue(r.duplicate());
        assertEquals(25, p.getGems());
    }

    @Test
    @DisplayName("Ten pulls cost 450, skip free pulls, and are rejected below 450 gems")
    void tenPull() {
        GachaPool pool = new GachaPool(new FixedRandom(0.96, 3));   // Oracle every time
        PlayerProfile p = new PlayerProfile();
        p.addGems(460);
        List<PullResult> results = pool.pullTen(p);
        assertEquals(10, results.size());
        assertFalse(results.get(0).duplicate());
        assertTrue(results.get(9).duplicate());
        assertEquals(460 - 450 + 9 * 25, p.getGems());
        assertEquals(3, p.getFreePulls());

        PlayerProfile poor = withGems(449);
        assertFalse(pool.canPullTen(poor));
        assertThrows(IllegalStateException.class, () -> pool.pullTen(poor));
        assertEquals(449, poor.getGems());
        assertThrows(IllegalArgumentException.class, () -> pool.pull(null));
        assertThrows(IllegalArgumentException.class, () -> new GachaPool(null));
    }
}
