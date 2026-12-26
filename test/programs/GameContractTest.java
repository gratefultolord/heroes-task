package programs;

import com.battle.heroes.army.programs.GeneratePreset;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;
import com.battle.heroes.army.programs.UnitTargetPathFinder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Field;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class GameContractTest {
    static Stream<Arguments> implementations() {
        return Stream.of(
                arguments(GeneratePreset.class, GeneratePresetImpl.class),
                arguments(SimulateBattle.class, SimulateBattleImpl.class),
                arguments(SuitableForAttackUnitsFinder.class, SuitableForAttackUnitsFinderImpl.class),
                arguments(UnitTargetPathFinder.class, UnitTargetPathFinderImpl.class)
        );
    }

    @ParameterizedTest
    @MethodSource("implementations")
    void canInstantiateImplementation(Class<?> contract, Class<?> implementation)
            throws ReflectiveOperationException {
        Object instance = implementation.getConstructor().newInstance();
        assertInstanceOf(contract, instance);
    }

    @Test
    void gameCanInjectBattleLog() throws ReflectiveOperationException {
        SimulateBattleImpl battle = new SimulateBattleImpl();
        PrintBattleLog log = (attacker, target) -> {};
        Field field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        assertSame(PrintBattleLog.class, field.getType());
        field.setAccessible(true);
        field.set(battle, log);
        assertSame(log, field.get(battle));
    }
}
