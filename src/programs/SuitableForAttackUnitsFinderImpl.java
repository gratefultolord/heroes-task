package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    private static final int FIELD_HEIGHT = 21;

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        // Библиотека группирует юнитов по x, а прикрытие определяется на одной линии y.
        Unit[] frontByY = new Unit[FIELD_HEIGHT];
        for (List<Unit> column : unitsByRow) {
            for (Unit unit : column) {
                if (!unit.isAlive()) {
                    continue;
                }
                int y = unit.getyCoordinate();
                Unit front = frontByY[y];
                if (front == null || (isLeftArmyTarget
                        ? unit.getxCoordinate() > front.getxCoordinate()
                        : unit.getxCoordinate() < front.getxCoordinate())) {
                    frontByY[y] = unit;
                }
            }
        }

        List<Unit> targets = new ArrayList<>();
        for (Unit front : frontByY) {
            if (front != null) {
                targets.add(front);
            }
        }
        return targets;
    }
}
