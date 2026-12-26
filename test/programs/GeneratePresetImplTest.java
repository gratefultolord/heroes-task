package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;
import static org.junit.jupiter.api.Assertions.*;

class GeneratePresetImplTest {
    private final GeneratePresetImpl generator = new GeneratePresetImpl();
    private final List<Unit> templates = List.of(
            unit("Knight", 30, 5, 50),
            unit("Swordsman", 20, 4, 40),
            unit("Pikeman", 15, 3, 30),
            unit("Archer", 10, 2, 20));

    @ParameterizedTest
    @ValueSource(ints = {0, 19, 20, 49, 50, 1500, Integer.MAX_VALUE})
    void respectsBudgetAndLimits(int budget) {
        Army army = generator.generate(templates, budget);
        assertEquals(army.getUnits().stream().mapToInt(Unit::getCost).sum(), army.getPoints());
        assertTrue(army.getPoints() <= budget);
        int expected = switch (budget) {
            case 0, 19 -> 0;
            case 20 -> 20;
            case 49 -> 40;
            case 50 -> 50;
            case 1500 -> 1500;
            default -> 1540;
        };
        assertEquals(expected, army.getPoints());
        assertTrue(counts(army).values().stream().allMatch(n -> n <= 11));
        checkPlacement(army);
    }

    @Test
    void usesGameTemplatesInInputOrderWhenBothRatiosTie() {
        Army army = generator.generate(templates, 1500);
        assertEquals(Map.of("Knight", 11L, "Swordsman", 11L, "Pikeman", 11L, "Archer", 9L),
                counts(army));
    }

    @Test
    void prioritizesAttackPerPointAndSpendsRemainderOnCheaperType() {
        Unit tank = unit("Tank", 500, 10, 50);
        Unit fighter = unit("Fighter", 5, 9, 40);
        Unit scout = unit("Scout", 1, 1, 10);
        Army army = generator.generate(List.of(tank, scout, fighter), 90);
        assertEquals(Map.of("Fighter", 2L, "Scout", 1L), counts(army));
        assertEquals(90, army.getPoints());
    }

    @Test
    void usesHealthPerPointWhenAttackRatiosTie() {
        Army army = generator.generate(List.of(unit("A", 30, 5, 50), unit("B", 28, 4, 40)), 50);
        assertEquals(Map.of("B", 1L), counts(army));
    }

    @Test
    void copiesStatsAndKeepsBonusesIndependent() {
        Unit source = new Unit("Original", "Archer", 10, 2, 20, "Ranged combat",
                Map.of("Knight", 1.5), Map.of("Pikeman", 0.5), 24, 8);
        List<Unit> units = generator.generate(List.of(source), 40).getUnits();
        Unit first = units.getFirst();
        Unit second = units.getLast();
        assertNotSame(source, first);
        assertNotSame(first, second);
        assertEquals(source.getAttackType(), first.getAttackType());
        assertEquals(source.getHealth(), first.getHealth());
        assertEquals(source.getBaseAttack(), first.getBaseAttack());
        assertEquals(source.getAttackBonuses(), first.getAttackBonuses());
        assertEquals(source.getDefenceBonuses(), first.getDefenceBonuses());
        first.getAttackBonuses().clear();
        first.getDefenceBonuses().clear();
        first.setHealth(1);
        assertEquals(Map.of("Knight", 1.5), second.getAttackBonuses());
        assertEquals(Map.of("Pikeman", 0.5), second.getDefenceBonuses());
        assertEquals(10, second.getHealth());
        assertEquals(24, source.getxCoordinate());
        assertEquals(8, source.getyCoordinate());
        assertEquals("Original", source.getName());
    }

    @Test
    void emptyInputAndRepeatedTypesDoNotCreateExtraUnits() {
        assertTrue(generator.generate(List.of(), 1500).getUnits().isEmpty());
        Unit knight = templates.getFirst();
        assertEquals(11, generator.generate(List.of(knight, knight), 1500).getUnits().size());
    }

    @Test
    void stopsWhenDeploymentZoneIsFull() {
        List<Unit> manyTypes = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            manyTypes.add(unit("Type" + i, 1, 1, 1));
        }
        Army army = generator.generate(manyTypes, 100);
        assertEquals(63, army.getUnits().size());
        assertEquals(63, army.getPoints());
        checkPlacement(army);
    }

    private static void checkPlacement(Army army) {
        Set<String> names = new HashSet<>();
        Set<String> cells = new HashSet<>();
        for (Unit unit : army.getUnits()) {
            int x = unit.getxCoordinate();
            int y = unit.getyCoordinate();
            assertTrue(unit.isAlive());
            assertTrue(x >= 0 && x <= 2 && y >= 0 && y <= 20);
            assertTrue(names.add(unit.getName()));
            assertTrue(cells.add(x + "," + y));
        }
    }

    private static Map<String, Long> counts(Army army) {
        return army.getUnits().stream().collect(groupingBy(Unit::getUnitType, counting()));
    }

    private static Unit unit(String type, int health, int attack, int cost) {
        return new Unit(type, type, health, attack, cost, "Close combat", Map.of(), Map.of(), 0, 0);
    }
}
