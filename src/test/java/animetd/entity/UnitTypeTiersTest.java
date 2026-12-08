package animetd.entity;

import animetd.logic.GameState;
import animetd.logic.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the 16 unit types: 4 lines x 4 rarities, with stats that grow with rarity.
 */
class UnitTypeTiersTest {

    @Test
    @DisplayName("16 types, one for every line and rarity, with unique names and sprite keys")
    void sixteenUniqueTypes() {
        assertEquals(16, UnitType.values().length);
        Set<String> names = new HashSet<>();
        Set<String> sprites = new HashSet<>();
        for (UnitLine line : UnitLine.values()) {
            for (Rarity rarity : Rarity.values()) {
                UnitType type = UnitType.of(line, rarity);
                assertSame(line, type.getLine());
                assertSame(rarity, type.getRarity());
                names.add(type.getDisplayName());
                sprites.add(type.getSpriteKey());
            }
        }
        assertEquals(16, names.size());
        assertEquals(16, sprites.size());
        assertEquals("unit/sword_saint", UnitType.SWORD_SAINT.getSpriteKey());
        assertSame(UnitType.SWORDSMAN, UnitType.of(UnitLine.SWORDSMAN, Rarity.COMMON));
    }

    @Test
    @DisplayName("Inside each line, attack and cost go up with rarity; cost goes up only a little")
    void statsGrowWithRarity() {
        for (UnitLine line : UnitLine.values()) {
            UnitType prev = null;
            for (Rarity rarity : Rarity.values()) {
                UnitType type = UnitType.of(line, rarity);
                if (prev != null) {
                    assertTrue(type.getCost() > prev.getCost(), type + " cost");
                    assertTrue(type.getDamage() >= prev.getDamage(), type + " damage");
                }
                prev = type;
            }
            assertTrue(prev.getCost() <= line.getBaseCost() * 1.4 + 1, line + " mythic cost");
        }
        assertEquals(110, UnitType.KNIGHT.getCost());
        assertEquals(39, UnitType.KNIGHT.getDamage());
        assertEquals(66, UnitType.SWORD_SAINT.getDamage());
        assertEquals(140, UnitType.SWORD_SAINT.getCost());
    }

    @Test
    @DisplayName("Each type creates its line's class with the type's cost, damage, rarity and sprite")
    void createsUnits() {
        for (UnitType type : UnitType.values()) {
            Unit unit = type.create(352, 160);
            assertSame(type, unit.getType());
            assertEquals(type.getCost(), unit.getCost(), type.name());
            assertEquals(type.getDamage(), unit.getDamage(), type.name());
            assertEquals(type.getRarity(), unit.getRarity());
            assertEquals(type.getSpriteKey(), unit.getSpriteKey());
        }
        assertInstanceOf(Swordsman.class, UnitType.PALADIN.create(0, 0));
        assertInstanceOf(Archer.class, UnitType.STAR_ARCHER.create(0, 0));
        assertInstanceOf(Mage.class, UnitType.ARCHMAGE.create(0, 0));
        assertInstanceOf(Support.class, UnitType.GODDESS.create(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Swordsman(0, 0, UnitType.ARCHER));
        assertThrows(IllegalArgumentException.class, () -> new Mage(0, 0, null));
        assertThrows(IllegalArgumentException.class, () -> UnitType.of(null, Rarity.RARE));
    }

    @Test
    @DisplayName("Support has no damage, so rarity makes its money skill and slow stronger")
    void supportScales() {
        Support common = new Support(0, 288);   // on the empty stage road (row 4)
        Support goddess = new Support(0, 288, UnitType.GODDESS);
        assertEquals(0, goddess.getDamage());
        assertEquals(50, common.getSkillMoney());
        assertEquals(110, goddess.getSkillMoney());

        GameState state = new GameState();
        NormalEnemy a = new NormalEnemy(state.getPath());
        NormalEnemy b = new NormalEnemy(state.getPath());
        common.attack(java.util.List.of(a));
        goddess.attack(java.util.List.of(b));
        // The common slow is gone after 2 s, the Goddess slow (4.4 s) is still on.
        a.update(2.5);
        b.update(2.5);
        assertEquals(a.getBaseSpeed(), a.getEffectiveSpeed(), 1e-9);
        assertTrue(b.getEffectiveSpeed() < b.getBaseSpeed());
    }

    @Test
    @DisplayName("A Void Sage burns harder than a Mage")
    void mageBurnScales() {
        Path path = new Path(new double[][] {{0, 0}, {2000, 0}});
        NormalEnemy a = new NormalEnemy(path);
        NormalEnemy b = new NormalEnemy(path);
        new Mage(0, 0).attack(java.util.List.of(a));
        new Mage(0, 0, UnitType.VOID_SAGE).attack(java.util.List.of(b));
        int afterHitA = a.getHp();
        int afterHitB = b.getHp();
        for (int i = 0; i < 20; i++) {
            a.update(0.1);
            b.update(0.1);
        }
        assertTrue(afterHitA - a.getHp() < afterHitB - b.getHp(), "burn damage");
    }
}
