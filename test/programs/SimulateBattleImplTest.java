package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.army.programs.computer.ComputerSwordsmanProgram;
import com.battle.heroes.army.programs.user.UserArcherProgram;
import com.battle.heroes.util.GameSpeedUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(5)
class SimulateBattleImplTest {
    private final SimulateBattleImpl battle = new SimulateBattleImpl();
    private final List<String> log = new ArrayList<>();

    @BeforeEach
    void attachLog() throws ReflectiveOperationException {
        Field field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(battle, (PrintBattleLog) (actor, target) ->
                log.add(actor.getName() + ">" + (target == null ? "-" : target.getName())));
    }

    @Test
    void strongestStartsAndOtherSideFinishesItsRemainingTurns() throws InterruptedException {
        Unit a = fighter("A", 4);
        Unit b = fighter("B", 8);
        Unit c = fighter("C", 6);
        Unit x = fighter("X", 10);
        action(x, () -> null);
        action(b, () -> b);
        action(c, () -> null);
        action(a, () -> kill(x));
        battle.simulate(army(a, b, c), army(x));
        assertEquals(List.of("X>-", "B>B", "C>-", "A>X"), log);
    }

    @Test
    void tiesFavorPlayerAndKeepInputOrder() throws InterruptedException {
        Unit a = fighter("A", 5);
        Unit b = fighter("B", 5);
        Unit x = fighter("X", 5);
        action(a, () -> null);
        action(x, () -> null);
        action(b, () -> kill(x));
        battle.simulate(army(a, b), army(x));
        assertEquals(List.of("A>-", "X>-", "B>X"), log);
    }

    @Test
    void skipsDeadBeforeTurnAndStopsImmediatelyAfterLastKill() throws InterruptedException {
        Unit a = fighter("A", 10);
        Unit b = fighter("B", 6);
        Unit c = fighter("C", 2);
        Unit x = fighter("X", 9);
        Unit y = fighter("Y", 1);
        Unit dead = kill(fighter("dead", 20));
        action(a, () -> kill(x));
        action(y, () -> null);
        action(b, () -> kill(y));
        battle.simulate(army(c, b, a), army(dead, y, x));
        assertEquals(List.of("A>X", "Y>-", "B>Y"), log);
    }

    @Test
    void rebuildsOrderWhenAttackChangesBetweenRounds() throws InterruptedException {
        Unit a = fighter("A", 8);
        Unit x = fighter("X", 3);
        action(a, () -> {
            x.setHealth(x.getHealth() - 1);
            return x;
        });
        action(x, () -> {
            if (x.getBaseAttack() == 9) {
                return kill(a);
            }
            x.setBaseAttack(9);
            return null;
        });
        battle.simulate(army(a), army(x));
        assertEquals(List.of("A>X", "X>-", "X>A"), log);
    }

    @Test
    void emptyOrDefeatedSideCannotFight() throws InterruptedException {
        Unit a = fighter("A", 4);
        battle.simulate(army(), army(a));
        battle.simulate(army(a), army(kill(fighter("X", 5))));
        assertTrue(log.isEmpty());
    }

    @Test
    void simultaneousDeathsEndBattle() throws InterruptedException {
        Unit a = fighter("A", 5);
        Unit x = fighter("X", 4);
        action(a, () -> {
            kill(a);
            return kill(x);
        });
        battle.simulate(army(a), army(x));
        assertEquals(List.of("A>X"), log);
        assertFalse(a.isAlive());
        assertFalse(x.isAlive());
    }

    @Test
    void retriesOneIdleRoundAndResetsCounterAfterDamage() throws InterruptedException {
        Unit a = fighter("A", 5);
        Unit x = fighter("X", 4);
        action(a, new Action() {
            int turn;

            public Unit attack() {
                return switch (++turn) {
                    case 1, 3 -> null;
                    case 2 -> {
                        x.setHealth(1);
                        yield x;
                    }
                    case 4 -> kill(x);
                    default -> fail("Unexpected extra turn");
                };
            }
        });
        action(x, () -> x);
        battle.simulate(army(a), army(x));
        assertEquals(List.of("A>-", "X>X", "A>X", "X>X", "A>-", "X>X", "A>X"), log);
    }

    @Test
    void stopsPersistentStalemateEvenIfTargetIsReturnedWithoutDamage() throws InterruptedException {
        Unit a = fighter("A", 5);
        Unit x = fighter("X", 4);
        action(a, () -> {
            assertTrue(log.size() < 4);
            return x;
        });
        action(x, () -> null);
        battle.simulate(army(a), army(x));
        assertEquals(List.of("A>X", "X>-", "A>X", "X>-"), log);
        assertTrue(a.isAlive() && x.isAlive());
    }

    @Test
    void propagatesInterruptionWithoutLoggingIncompleteAttack() {
        Unit a = fighter("A", 9);
        action(a, () -> { throw new InterruptedException(); });
        assertThrows(InterruptedException.class, () -> battle.simulate(army(a), army(fighter("X", 1))));
        assertTrue(log.isEmpty());
    }

    @Test
    void runsLibraryProgramsWithRealTargetAndPathFinders() throws InterruptedException {
        Unit archer = new Unit("A", "Archer", 10, 2, 20, "Ranged combat", Map.of(), Map.of(), 24, 5);
        Unit sword = new Unit("X", "Swordsman", 20, 4, 40, "Close combat", Map.of(), Map.of(), 2, 5);
        Army players = army(archer);
        Army computers = army(sword);
        GameSpeedUtil speed = new GameSpeedUtil(0);
        archer.setProgram(new UserArcherProgram(archer, players, computers, speed));
        sword.setProgram(new ComputerSwordsmanProgram(sword, computers, players, speed,
                new SuitableForAttackUnitsFinderImpl(), new UnitTargetPathFinderImpl()));
        battle.simulate(players, computers);
        assertEquals(List.of("X>A", "A>X", "X>A", "A>X", "X>A"), log);
        assertFalse(archer.isAlive());
        assertEquals(16, sword.getHealth());
        assertEquals(2, sword.getxCoordinate());
    }

    @Test
    void processesLargeUnequalQueuesWithoutDuplicateTurns() throws InterruptedException {
        Army players = new Army();
        Army computers = new Army();
        for (int i = 0; i < 5000; i++) {
            Unit a = fighter("A" + i, 10);
            Unit x = fighter("X" + i, 5);
            action(a, () -> kill(x));
            action(x, () -> null);
            players.getUnits().add(a);
            computers.getUnits().add(x);
        }
        battle.simulate(players, computers);
        assertEquals(9999, log.size());
        assertEquals(9999, log.stream().distinct().count());
        assertTrue(computers.getUnits().stream().noneMatch(Unit::isAlive));
    }

    private static Army army(Unit... units) {
        return new Army(List.of(units));
    }

    private static Unit fighter(String name, int attack) {
        return new Unit(name, "Knight", 10, attack, 50, "Close combat", Map.of(), Map.of(), 0, 0);
    }

    private static Unit kill(Unit target) {
        target.setHealth(0);
        target.setAlive(false);
        return target;
    }

    private interface Action {
        Unit attack() throws InterruptedException;
    }

    private static void action(Unit actor, Action action) {
        actor.setProgram(new Program(actor, null, null, null) {
            @Override
            public Unit attack() throws InterruptedException {
                return action.attack();
            }
        });
    }
}
