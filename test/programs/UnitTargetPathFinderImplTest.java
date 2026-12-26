package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UnitTargetPathFinderImplTest {
    private final UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();

    @Test
    void matchesExampleFromSpecification() {
        List<Edge> path = checkPath(unit(1, 2), unit(0, 0), List.of(), 2);
        assertCell(path.get(1), 0, 1);
    }

    @ParameterizedTest
    @CsvSource({
            "0, 0, 26, 20",
            "26, 20, 0, 0",
            "0, 20, 26, 0",
            "26, 0, 26, 20",
            "26, 20, 0, 20",
            "1, 1, 2, 2",
            "10, 5, 9, 5",
            "5, 5, 5, 5"
    })
    void takesMinimumNumberOfStepsOnOpenField(int x, int y, int tx, int ty) {
        checkPath(unit(x, y), unit(tx, ty), List.of(), Math.max(Math.abs(tx - x), Math.abs(ty - y)));
    }

    @Test
    void takesShortestDetourAroundWall() {
        // The wall reaches the top edge. Crossing x=3 requires reaching y=4 or higher.
        List<Unit> wall = List.of(unit(3, 0), unit(3, 1), unit(3, 2), unit(3, 3));
        checkPath(unit(1, 1), unit(5, 1), wall, 6);
    }

    @Test
    void deadUnitDoesNotBlockTheOnlyShortestRoute() {
        Unit dead = unit(1, 1);
        dead.setAlive(false);
        checkPath(unit(0, 0), unit(2, 2), List.of(dead), 2);
    }

    @Test
    void cannotCrossFullHeightWallOrWrapAroundField() {
        List<Unit> wall = new ArrayList<>();
        for (int y = 0; y < 21; y++) {
            wall.add(unit(13, y));
        }
        assertTrue(finder.getTargetPath(unit(0, 0), unit(26, 20), wall).isEmpty());
    }

    @Test
    void returnsEmptyPathWhenTargetIsSurrounded() {
        List<Unit> blockers = List.of(unit(25, 19), unit(25, 20), unit(26, 19));
        assertTrue(finder.getTargetPath(unit(0, 0), unit(26, 20), blockers).isEmpty());
    }

    @Test
    void recalculatesPathWhenUnitDiesBetweenCalls() {
        Unit blocker = unit(1, 1);
        Unit start = unit(0, 0);
        Unit goal = unit(2, 2);
        checkPath(start, goal, List.of(blocker), 3);
        blocker.setAlive(false);
        checkPath(start, goal, List.of(blocker), 2);
    }

    private List<Edge> checkPath(Unit start, Unit goal, List<Unit> obstacles, int steps) {
        List<Unit> units = new ArrayList<>(obstacles);
        units.add(start);
        units.add(goal);
        List<Edge> path = finder.getTargetPath(start, goal, List.copyOf(units));
        assertEquals(steps + 1, path.size());
        assertCell(path.getFirst(), start.getxCoordinate(), start.getyCoordinate());
        assertCell(path.getLast(), goal.getxCoordinate(), goal.getyCoordinate());
        Set<Integer> visited = new HashSet<>();
        Edge previous = null;
        for (Edge edge : path) {
            int x = edge.getX();
            int y = edge.getY();
            assertTrue(x >= 0 && x < 27 && y >= 0 && y < 21);
            assertTrue(visited.add(y * 27 + x));
            for (Unit obstacle : obstacles) {
                assertFalse(obstacle.isAlive() && obstacle.getxCoordinate() == x && obstacle.getyCoordinate() == y);
            }
            if (previous != null) {
                assertEquals(1, Math.max(Math.abs(previous.getX() - x), Math.abs(previous.getY() - y)));
            }
            previous = edge;
        }
        return path;
    }

    private static void assertCell(Edge cell, int x, int y) {
        assertEquals(x, cell.getX());
        assertEquals(y, cell.getY());
    }

    private static Unit unit(int x, int y) {
        return new Unit("unit-" + x + "-" + y, "Knight", 10, 5, 20, "Close combat",
                Map.of(), Map.of(), x, y);
    }
}
