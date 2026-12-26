package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int CELL_COUNT = WIDTH * HEIGHT;
    private static final int UNVISITED = -1;
    private static final int BLOCKED = -2;
    private static final int[][] DIRECTIONS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int start = cellOf(attackUnit);
        int target = cellOf(targetUnit);
        int[] next = new int[CELL_COUNT];
        Arrays.fill(next, UNVISITED);
        for (Unit unit : existingUnitList) {
            if (unit.isAlive()) {
                int cell = cellOf(unit);
                if (cell != start && cell != target) {
                    next[cell] = BLOCKED;
                }
            }
        }

        // Ищем от цели, чтобы next указывал в направлении движения атакующего.
        int[] queue = new int[CELL_COUNT];
        int head = 0;
        int tail = 0;
        next[target] = target;
        queue[tail++] = target;
        while (head < tail && next[start] == UNVISITED) {
            int current = queue[head++];
            for (int[] direction : DIRECTIONS) {
                int x = current % WIDTH + direction[0];
                int y = current / WIDTH + direction[1];
                if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT) {
                    continue;
                }
                int neighbor = y * WIDTH + x;
                if (next[neighbor] == UNVISITED) {
                    next[neighbor] = current;
                    queue[tail++] = neighbor;
                }
            }
        }

        if (next[start] == UNVISITED) {
            return List.of();
        }
        List<Edge> path = new ArrayList<>();
        for (int cell = start; cell != target; cell = next[cell]) {
            path.add(new Edge(cell % WIDTH, cell / WIDTH));
        }
        path.add(new Edge(target % WIDTH, target / WIDTH));
        return path;
    }

    private static int cellOf(Unit unit) {
        return unit.getyCoordinate() * WIDTH + unit.getxCoordinate();
    }
}
