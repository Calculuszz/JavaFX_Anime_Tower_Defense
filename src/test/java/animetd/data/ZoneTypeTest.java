package animetd.data;

import animetd.entity.UnitLine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the table in {@link ZoneType}: MELEE takes Swordsman and Support, RANGED takes
 * Archer, Mage and Support.
 */
class ZoneTypeTest {

    @Test
    @DisplayName("MELEE takes Swordsman and Support only")
    void melee() {
        assertTrue(ZoneType.MELEE.allows(UnitLine.SWORDSMAN));
        assertTrue(ZoneType.MELEE.allows(UnitLine.SUPPORT));
        assertFalse(ZoneType.MELEE.allows(UnitLine.ARCHER));
        assertFalse(ZoneType.MELEE.allows(UnitLine.MAGE));
        assertEquals(EnumSet.of(UnitLine.SWORDSMAN, UnitLine.SUPPORT), ZoneType.MELEE.getAllowedLines());
    }

    @Test
    @DisplayName("RANGED takes Archer, Mage and Support only")
    void ranged() {
        assertTrue(ZoneType.RANGED.allows(UnitLine.ARCHER));
        assertTrue(ZoneType.RANGED.allows(UnitLine.MAGE));
        assertTrue(ZoneType.RANGED.allows(UnitLine.SUPPORT));
        assertFalse(ZoneType.RANGED.allows(UnitLine.SWORDSMAN));
    }

    @Test
    @DisplayName("getAllowedLines returns a copy, so the rule cannot be changed from outside")
    void allowedLinesIsCopy() {
        ZoneType.MELEE.getAllowedLines().add(UnitLine.MAGE);
        assertFalse(ZoneType.MELEE.allows(UnitLine.MAGE));
    }

    @Test
    @DisplayName("ZoneData corners can be given in any order")
    void cornersAnyOrder() {
        ZoneData zone = new ZoneData(ZoneType.RANGED, new int[] {6, 4}, new int[] {2, 3});
        assertEquals(2, zone.minCol());
        assertEquals(6, zone.maxCol());
        assertEquals(3, zone.minRow());
        assertEquals(4, zone.maxRow());
    }
}
