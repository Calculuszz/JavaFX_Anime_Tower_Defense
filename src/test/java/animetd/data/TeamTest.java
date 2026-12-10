package animetd.data;

import animetd.entity.UnitLine;
import animetd.entity.UnitType;
import animetd.logic.GameState;
import animetd.logic.PlaceResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the team rules, the starter pack, using a team in a stage, and saving them.
 */
class TeamTest {

    @Test
    @DisplayName("A new player owns the 4 Commons, and they are the team")
    void starterPack() {
        PlayerProfile p = new PlayerProfile();
        assertEquals(List.of(UnitType.SWORDSMAN, UnitType.ARCHER, UnitType.MAGE, UnitType.SUPPORT),
                p.getInventory().getOwned());
        assertEquals(List.of(UnitType.SWORDSMAN, UnitType.ARCHER, UnitType.MAGE, UnitType.SUPPORT),
                p.getTeam().getTypes());
    }

    @Test
    @DisplayName("A slot takes an owned type of its own line; other lines and unowned types are rejected")
    void slotRules() {
        PlayerProfile p = new PlayerProfile();
        assertThrows(IllegalArgumentException.class,
                () -> p.setTeamMember(UnitLine.SWORDSMAN, UnitType.KNIGHT));        // not owned
        p.getInventory().add(UnitType.KNIGHT);
        assertThrows(IllegalArgumentException.class,
                () -> p.setTeamMember(UnitLine.ARCHER, UnitType.KNIGHT));           // wrong line
        p.setTeamMember(UnitLine.SWORDSMAN, UnitType.KNIGHT);
        assertEquals(UnitType.KNIGHT, p.getTeam().get(UnitLine.SWORDSMAN));
        assertTrue(p.getTeam().contains(UnitType.KNIGHT));
        assertFalse(p.getTeam().contains(UnitType.SWORDSMAN));
        assertEquals(4, p.getTeam().getTypes().size());
        assertThrows(IllegalArgumentException.class, () -> p.setTeamMember(null, UnitType.KNIGHT));
    }

    @Test
    @DisplayName("getTeam is a copy: changing the profile later does not change a running stage")
    void teamIsCopied() {
        PlayerProfile p = new PlayerProfile();
        Team before = p.getTeam();
        p.getInventory().add(UnitType.RANGER);
        p.setTeamMember(UnitLine.ARCHER, UnitType.RANGER);
        assertEquals(UnitType.ARCHER, before.get(UnitLine.ARCHER));
    }

    @Test
    @DisplayName("In a stage only team types can be placed; others give NOT_IN_TEAM and cost nothing")
    void notInTeam() {
        PlayerProfile p = new PlayerProfile();
        p.getInventory().add(UnitType.PALADIN);
        p.setTeamMember(UnitLine.SWORDSMAN, UnitType.PALADIN);
        GameState state = new GameState(StageId.STAGE_1.load(), p.getTeam());
        assertEquals(List.of(UnitType.PALADIN, UnitType.ARCHER, UnitType.MAGE, UnitType.SUPPORT),
                state.getTeamTypes());
        assertEquals(PlaceResult.NOT_IN_TEAM, state.placeUnit(UnitType.SWORDSMAN, 3, 2));
        assertEquals(300, state.getMoney());
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.PALADIN, 3, 2));
        assertEquals(300 - UnitType.PALADIN.getCost(), state.getMoney());
        assertThrows(IllegalArgumentException.class, () -> new GameState(StageId.STAGE_1.load(), null));
    }

    @Test
    @DisplayName("The old constructor plays with the Common team")
    void defaultTeam() {
        GameState state = new GameState(StageId.STAGE_1.load());
        assertEquals(PlaceResult.OK, state.placeUnit(UnitType.SWORDSMAN, 3, 2));
        assertEquals(PlaceResult.NOT_IN_TEAM, state.placeUnit(UnitType.GODDESS, 4, 2));
    }

    @Test
    @DisplayName("Save data keeps free pulls, inventory and team; a Step 4 save gets the defaults")
    void saveDataWithGacha() {
        PlayerProfile p = new PlayerProfile();
        p.useFreePull();
        p.getInventory().add(UnitType.SORCERER);
        p.setTeamMember(UnitLine.MAGE, UnitType.SORCERER);
        PlayerProfile back = PlayerProfile.fromSaveData(p.toSaveData());
        assertEquals(2, back.getFreePulls());
        assertTrue(back.getInventory().owns(UnitType.SORCERER));
        assertEquals(UnitType.SORCERER, back.getTeam().get(UnitLine.MAGE));
        assertEquals(p.toSaveData(), back.toSaveData());

        PlayerProfile old = PlayerProfile.fromSaveData(Map.of("gems", 100.0,
                "cleared", List.of("STAGE_1"), "stars", Map.of("STAGE_1", 2.0)));
        assertEquals(100, old.getGems());
        assertEquals(PlayerProfile.STARTING_FREE_PULLS, old.getFreePulls());
        assertEquals(4, old.getInventory().size());
        assertEquals(UnitType.MAGE, old.getTeam().get(UnitLine.MAGE));

        assertThrows(IllegalArgumentException.class, () -> PlayerProfile.fromSaveData(
                Map.of("team", Map.of("MAGE", "VOID_SAGE"))));                      // not owned
        assertThrows(IllegalArgumentException.class, () -> PlayerProfile.fromSaveData(
                Map.of("inventory", List.of("DRAGON"))));
    }
}
