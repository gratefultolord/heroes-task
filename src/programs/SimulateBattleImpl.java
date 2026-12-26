package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    private static final int MAX_IDLE_ROUNDS = 2;
    // Игра заменяет журнал через рефлексию.
    private PrintBattleLog printBattleLog = (attacker, target) -> {};

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        int idleRounds = 0;
        long health = totalHealth(playerArmy) + totalHealth(computerArmy);
        while (idleRounds < MAX_IDLE_ROUNDS) {
            TurnOrder player = new TurnOrder(playerArmy);
            TurnOrder computer = new TurnOrder(computerArmy);
            if (!player.hasSurvivors() || !computer.hasSurvivors()) {
                return;
            }

            boolean playerTurn = player.strongestAttack() >= computer.strongestAttack();
            while (player.hasSurvivors() && computer.hasSurvivors()) {
                TurnOrder side = playerTurn ? player : computer;
                TurnOrder opponent = playerTurn ? computer : player;
                Unit actor = side.poll();
                if (actor == null) {
                    actor = opponent.poll();
                    if (actor == null) {
                        break;
                    }
                } else {
                    playerTurn = !playerTurn;
                }

                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
                Unit target = actor.getProgram().attack();
                printBattleLog.printBattleLog(actor, target);
            }
            if (!player.hasSurvivors() || !computer.hasSurvivors()) {
                return;
            }
            long remaining = totalHealth(playerArmy) + totalHealth(computerArmy);
            idleRounds = remaining < health ? 0 : idleRounds + 1;
            health = remaining;
        }
    }

    private static long totalHealth(Army army) {
        long health = 0;
        for (Unit unit : army.getUnits()) {
            if (unit.isAlive()) {
                health += unit.getHealth();
            }
        }
        return health;
    }

    private static final class TurnOrder {
        private final List<Unit> units = new ArrayList<>();
        // Уже ходивший боец по-прежнему может оставаться живой целью.
        private int firstAlive;
        private int nextTurn;

        TurnOrder(Army army) {
            for (Unit unit : army.getUnits()) {
                if (unit.isAlive()) {
                    units.add(unit);
                }
            }
            units.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());
        }

        int strongestAttack() {
            return units.getFirst().getBaseAttack();
        }

        boolean hasSurvivors() {
            while (firstAlive < units.size() && !units.get(firstAlive).isAlive()) {
                firstAlive++;
            }
            return firstAlive < units.size();
        }

        Unit poll() {
            while (nextTurn < units.size()) {
                Unit unit = units.get(nextTurn++);
                if (unit.isAlive()) {
                    return unit;
                }
            }
            return null;
        }
    }
}
