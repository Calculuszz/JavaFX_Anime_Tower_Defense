package animetd.data;

import animetd.entity.UnitLine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the table in {@link ZoneType}: each zone takes only its own line.
 */
class ZoneTypeTest {

    @Test
    @DisplayName("SWORDSMAN_ONLY takes Swordsman only")
    void swordsmanOnly() {
        assertTrue(ZoneType.SWORDSMAN_ONLY.allows(UnitLine.SWORDSMAN));
        assertFalse(ZoneType.SWORDSMAN_ONLY.allows(UnitLine.ARCHER));
        assertFalse(ZoneType.SWORDSMAN_ONLY.allows(UnitLine.MAGE));
        assertFalse(ZoneType.SWORDSMAN_ONLY.allows(UnitLine.SUPPORT));
        assertEquals(UnitLine.SWORDSMAN, ZoneType.SWORDSMAN_ONLY.getAllowedLine());
    }

    @Test
    @DisplayName("ARCHER_ONLY takes Archer only")
    void archerOnly() {
        assertTrue(ZoneType.ARCHER_ONLY.allows(UnitLine.ARCHER));
        assertFalse(ZoneType.ARCHER_ONLY.allows(UnitLine.SWORDSMAN));
        assertFalse(ZoneType.ARCHER_ONLY.allows(UnitLine.MAGE));
        assertFalse(ZoneType.ARCHER_ONLY.allows(UnitLine.SUPPORT));
        assertEquals(UnitLine.ARCHER, ZoneType.ARCHER_ONLY.getAllowedLine());
    }

    @Test
    @DisplayName("ZoneData corners can be given in any order")
    void cornersAnyOrder() {
        ZoneData zone = new ZoneData(ZoneType.ARCHER_ONLY, new int[] {6, 4}, new int[] {2, 3});
        assertEquals(2, zone.minCol());
        assertEquals(6, zone.maxCol());
        assertEquals(3, zone.minRow());
        assertEquals(4, zone.maxRow());
    }
}
