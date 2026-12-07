package animetd.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Tests that every unit type creates the right class at the right place for its price.
 */
class UnitTypeTest {

    @Test
    @DisplayName("Each type creates its own class")
    void createsRightClass() {
        assertInstanceOf(Swordsman.class, UnitType.SWORDSMAN.create(0, 0));
        assertInstanceOf(Archer.class, UnitType.ARCHER.create(0, 0));
        assertInstanceOf(Mage.class, UnitType.MAGE.create(0, 0));
        assertInstanceOf(Support.class, UnitType.SUPPORT.create(0, 0));
    }

    @Test
    @DisplayName("The type's cost matches the unit it creates, and the unit is at (x, y)")
    void costAndPosition() {
        for (UnitType type : UnitType.values()) {
            Unit unit = type.create(352, 160);
            assertEquals(type.getCost(), unit.getCost(), type.name());
            assertEquals(352, unit.getX());
            assertEquals(160, unit.getY());
        }
    }
}
