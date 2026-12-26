package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int TYPE_LIMIT = 11;
    private static final int WIDTH = 3;
    private static final int HEIGHT = 21;
    private static final int CAPACITY = WIDTH * HEIGHT;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> candidates = new ArrayList<>(unitList);
        List<Unit> units = new ArrayList<>();
        int remaining = maxPoints;

        while (remaining > 0 && units.size() < CAPACITY) {
            Unit best = bestAffordable(candidates, remaining);
            if (best == null) {
                break;
            }
            int count = Math.min(TYPE_LIMIT, remaining / best.getCost());
            count = Math.min(count, CAPACITY - units.size());
            for (int i = 1; i <= count; i++) {
                units.add(createUnit(best, i, units.size()));
            }
            remaining -= count * best.getCost();
            candidates.removeIf(unit -> unit.getUnitType().equals(best.getUnitType()));
        }

        Army army = new Army(units);
        army.setPoints(maxPoints - remaining);
        return army;
    }

    private static Unit bestAffordable(List<Unit> candidates, int budget) {
        Unit best = null;
        for (Unit unit : candidates) {
            if (unit.getCost() > 0 && unit.getCost() <= budget
                    && (best == null || moreEfficient(unit, best))) {
                best = unit;
            }
        }
        return best;
    }

    private static boolean moreEfficient(Unit a, Unit b) {
        // Сравниваем дроби без округления. Произведение двух int помещается в long.
        long attackA = (long) a.getBaseAttack() * b.getCost();
        long attackB = (long) b.getBaseAttack() * a.getCost();
        if (attackA != attackB) {
            return attackA > attackB;
        }
        return (long) a.getHealth() * b.getCost() > (long) b.getHealth() * a.getCost();
    }

    private static Unit createUnit(Unit template, int number, int position) {
        // Заполняем зону компьютера от переднего столбца к тылу.
        int x = WIDTH - 1 - position / HEIGHT;
        int y = position % HEIGHT;
        return new Unit(template.getUnitType() + " " + number, template.getUnitType(),
                template.getHealth(), template.getBaseAttack(), template.getCost(),
                template.getAttackType(), new HashMap<>(template.getAttackBonuses()),
                new HashMap<>(template.getDefenceBonuses()), x, y);
    }
}
