package programs;

import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuitableForAttackUnitsFinderImplTest {
    private final SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void selectsExposedUnitForEveryArrangementOfThreeCells(boolean left) {
        int startX = left ? 0 : 24;
        // Each cell is empty (0), occupied by a dead unit (1) or a living unit (2).
        for (int pattern = 0; pattern < 27; pattern++) {
            List<Unit> first = cell(startX, pattern % 3);
            List<Unit> middle = cell(startX + 1, pattern / 3 % 3);
            List<Unit> last = cell(startX + 2, pattern / 9);
            List<List<Unit>> frontToBack = left
                    ? List.of(last, middle, first)
                    : List.of(first, middle, last);
            List<Unit> expected = frontToBack.stream()
                    .flatMap(List::stream).filter(Unit::isAlive).limit(1).toList();

            assertEquals(expected, finder.getSuitableUnits(List.of(middle, first, last), left),
                    "pattern=" + pattern + ", left=" + left);
        }
    }

    @Test
    void treatsEachYIndependentlyIncludingFieldBoundaries() {
        Unit top = unit(24, 0);
        Unit bottom = unit(25, 20);
        Unit center = unit(26, 10);
        List<List<Unit>> columns = List.of(
                List.of(top), List.of(bottom, unit(25, 0)), List.of(unit(26, 20), center));

        List<Unit> targets = finder.getSuitableUnits(columns, false);

        assertEquals(3, targets.size());
        assertEquals(Set.of(top, bottom, center), Set.copyOf(targets));
    }

    @Test
    void returnsEmptyListForEmptyArmy() {
        assertTrue(finder.getSuitableUnits(List.of(), true).isEmpty());
    }

    @Test
    void gameCanReorderTargetsWithoutChangingInput() {
        Unit a = unit(2, 1);
        Unit b = unit(2, 5);
        List<List<Unit>> columns = List.of(List.of(), List.of(), List.of(a, b));
        List<Unit> targets = finder.getSuitableUnits(columns, true);

        Collections.swap(targets, 0, 1);
        assertEquals(List.of(a, b), columns.get(2));
        assertEquals(Set.of(a, b), Set.copyOf(targets));
    }

    private static List<Unit> cell(int x, int state) {
        if (state == 0) {
            return List.of();
        }
        Unit unit = unit(x, 7);
        unit.setAlive(state == 2);
        return List.of(unit);
    }

    private static Unit unit(int x, int y) {
        return new Unit("unit-" + x + "-" + y, "Knight", 10, 5, 20, "melee",
                Map.of(), Map.of(), x, y);
    }
}
