package command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import event.GameEventType;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import model.GamePhase;
import org.junit.jupiter.api.Test;
import testsupport.CommandTestBase;

/** A GameEngine értesíti a figyelőt a megoldott játékokról. */
class GameEngineResultTest extends CommandTestBase {

    private final List<String> solved = new ArrayList<>();

    private void play(String script, GameEndListener listener) {
        LevelStarter starter = new LevelStarter(levelService, publisher);
        CommandRegistry registry = new CommandRegistry();
        registry.register(new SetName(publisher));
        registry.register(new LoadLevel(starter));
        registry.register(new MoveVehicle(publisher));
        registry.register(new Exit());
        new GameEngine(state, registry, publisher, new Scanner(script), listener).run();
    }

    @Test
    void listenerIsCalledOnceWithTheResult() {
        play("name Anna\nload sample\nmove B down 2\nmove X right 4\nexit\n",
                (player, level, moves) -> solved.add(player + "|" + level + "|" + moves));

        assertEquals(List.of("Anna|sample|2"), solved);
    }

    @Test
    void listenerIsNotCalledWithoutASolution() {
        play("name Anna\nload sample\nmove B down 2\nexit\n",
                (player, level, moves) -> solved.add("hívás"));

        assertTrue(solved.isEmpty());
        assertEquals(GamePhase.PLAYING, state.getPhase());
    }

    @Test
    void failingListenerIsReportedAndTheGameStaysSolved() {
        play("name Anna\nload sample\nmove B down 2\nmove X right 4\nexit\n", (player, level, moves) -> {
            throw new IllegalStateException("tele a lemez");
        });

        assertEquals(GamePhase.SOLVED, state.getPhase());
        assertEquals(1, count(GameEventType.ERROR));
        assertTrue(anyMessageContains(GameEventType.ERROR, "tele a lemez"));
        assertTrue(state.isExitRequested());
    }
}
