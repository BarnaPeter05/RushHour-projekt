package command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import businesslogic.LeaderboardService;
import event.GameEventType;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import testsupport.CommandTestBase;
import testsupport.InMemoryScoreRepository;

/** Két játékos végigjátszik egy pályát, majd a ranglista megmutatja a sorrendet. */
class LeaderboardPlayTest extends CommandTestBase {

    private final InMemoryScoreRepository repository = new InMemoryScoreRepository();

    private void play(String script) {
        LeaderboardService leaderboard = new LeaderboardService(repository, 10);
        LevelStarter starter = new LevelStarter(levelService, publisher);
        CommandRegistry registry = new CommandRegistry();
        registry.register(new SetName(publisher));
        registry.register(new LoadLevel(starter));
        registry.register(new MoveVehicle(publisher));
        registry.register(new ShowLeaderboard(leaderboard, levelService, publisher));
        registry.register(new Exit());
        new GameEngine(state, registry, publisher, new Scanner(script), new ResultRecorder(leaderboard, publisher))
                .run();
    }

    @Test
    void twoPlayersAreRankedByTheirMoves() {
        play("name Anna\nload sample\nmove B down 2\nmove X right 4\n"
                + "name Bela\nload sample\nmove X right 1\nmove B down 2\nmove X right 3\n"
                + "leaderboard sample\nexit\n");

        assertEquals(2, repository.all().size());
        assertTrue(anyMessageContains(GameEventType.INFO, " 1. Anna - 2 lépés"));
        assertTrue(anyMessageContains(GameEventType.INFO, " 2. Bela - 3 lépés"));
        assertEquals(0, count(GameEventType.ERROR));
        assertEquals(0, count(GameEventType.INVALID_MOVE));
    }

    @Test
    void solvingReportsTheRankImmediately() {
        play("name Anna\nload sample\nmove B down 2\nmove X right 4\nexit\n");

        assertTrue(anyMessageContains(GameEventType.INFO, "Eredményed rögzítve"));
        assertTrue(anyMessageContains(GameEventType.GAME_ENDED, "2 lépésből"));
    }
}
