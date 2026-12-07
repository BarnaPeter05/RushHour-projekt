package command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import businesslogic.AiOpponent;
import businesslogic.AiStrategy;
import businesslogic.BoardService;
import businesslogic.LevelService;
import businesslogic.map.parser.MapParser;
import businesslogic.map.validation.ExitRowValidator;
import businesslogic.map.validation.NotSolvedValidator;
import event.GameEventType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import model.Board;
import model.Direction;
import model.GamePhase;
import model.Move;
import model.Orientation;
import model.Position;
import model.Vehicle;
import org.junit.jupiter.api.Test;
import testsupport.CommandTestBase;
import testsupport.FakeLevelSource;

/** Teljes játékmenetek a GameEngine-en át, ugyanazzal a parancskészlettel, mint a Main-ben. */
class GamePlayTest extends CommandTestBase {

    private void play(String script) {
        play(script, new LevelStarter(levelService, publisher));
    }

    private void play(String script, LevelStarter starter) {
        CommandRegistry registry = new CommandRegistry();
        registry.register(new Help(publisher, registry::getCommands));
        registry.register(new SetName(publisher));
        registry.register(new ListLevels(levelService, publisher));
        registry.register(new LoadLevel(starter));
        registry.register(new VersusLevel(starter, publisher));
        registry.register(new ShowBoard(publisher));
        registry.register(new ListMoves(publisher));
        registry.register(new MoveVehicle(publisher));
        registry.register(new Restart(starter));
        registry.register(new BackToMenu(publisher));
        registry.register(new Exit());
        new GameEngine(state, registry, publisher, new Scanner(script)).run();
    }

    @Test
    void aWholeGameCanBePlayedAndSolved() {
        play("name Anna\nlevels\nload sample\nboard\nmoves\nmove B down 2\nmove X right 4\nexit\n");

        assertEquals(GamePhase.SOLVED, state.getPhase());
        assertTrue(anyMessageContains(GameEventType.GAME_ENDED, "Anna"));
        assertTrue(anyMessageContains(GameEventType.GAME_ENDED, "sample pályát 2 lépésből"));
        assertEquals(0, count(GameEventType.INVALID_COMMAND));
        assertEquals(0, count(GameEventType.INVALID_MOVE));
        assertEquals(0, count(GameEventType.ERROR));
    }

    @Test
    void commandsOutsideTheirPhaseAreRefused() {
        play("move B down 1\nload sample\nexit\n");

        assertEquals(1, count(GameEventType.INVALID_COMMAND));
        assertEquals(1, count(GameEventType.INVALID_MOVE));
        assertTrue(anyMessageContains(GameEventType.INVALID_MOVE, "Előbb add meg a neved"));
        assertEquals(GamePhase.MENU, state.getPhase());
    }

    @Test
    void illegalMovesAreReportedAndTheGameContinues() {
        play("name Anna\nload sample\nmove X right 3\nmove B down 2\nmove X right 4\nexit\n");

        assertEquals(1, count(GameEventType.INVALID_MOVE));
        assertTrue(anyMessageContains(GameEventType.INVALID_MOVE, "Szabálytalan lépés"));
        assertTrue(anyMessageContains(GameEventType.GAME_ENDED, "2 lépésből"));
        assertEquals(GamePhase.SOLVED, state.getPhase());
    }

    @Test
    void aSolvedGameCanBeRestartedOrAbandoned() {
        play("name Anna\nload sample\nmove B down 2\nmove X right 4\nrestart\nboard\nmenu\nexit\n");

        assertEquals(GamePhase.MENU, state.getPhase());
        assertTrue(anyMessageContains(GameEventType.INFO, "Lépések: 0"));
        assertEquals(1, count(GameEventType.GAME_ENDED));
    }

    @Test
    void anotherLevelCanBeLoadedAfterSolving() {
        play("name Anna\nload sample\nmove B down 2\nmove X right 4\nload sample\nexit\n");

        assertEquals(GamePhase.PLAYING, state.getPhase());
        assertEquals(0, state.getBoardService().getMoveCount());
    }

    @Test
    void playerWinsVersusWhenSolvingBeforeTheAi() {
        List<String> map = List.of(
                "# target A RIGHT 2",
                "# target B LEFT 4",
                ". C C . . .",
                ". . . . . .",
                "A A . . . .",
                ". . . . . .",
                ". . B B . .",
                "E E . . . .");
        LevelService versusLevels = new LevelService(new FakeLevelSource(        Map.of("versus-easy", map)), new MapParser(6),
                List.of(new ExitRowValidator(2), new NotSolvedValidator()));
        LevelStarter starter = new LevelStarter(versusLevels, publisher);
        play("name Anna\nversus easy\nmove A right 6\nexit\n", starter);

        assertEquals(GamePhase.SOLVED, state.getPhase());
        assertEquals(1, state.getBoardService().getMoveCount());
        assertTrue(anyMessageContains(GameEventType.GAME_ENDED, "Gratulálok, Anna!"));
        assertEquals(0, state.getAiOpponent().getMoveCount());
        assertTrue(state.getBoardService().getBoardDisplay().contains("B"));
        assertTrue(state.getBoardService().getBoardDisplay().indexOf('A') < 0);
    }

    @Test
    void versusWithoutDifficultyShowsAvailableOptions() {
        LevelStarter starter = new LevelStarter(LevelService.createDefault(), publisher);
        play("name Anna\nversus\nexit\n", starter);

        assertEquals(GamePhase.MENU, state.getPhase());
        assertTrue(anyMessageContains(GameEventType.INFO, "versus easy"));
        assertTrue(anyMessageContains(GameEventType.INFO, "versus medium"));
        assertTrue(anyMessageContains(GameEventType.INFO, "versus hard"));
    }

    @Test
    void eachVersusDifficultyLoadsItsOwnLevel() {
        LevelStarter starter = new LevelStarter(LevelService.createDefault(), publisher);
        play("name Anna\nversus hard\nexit\n", starter);

        assertEquals(GamePhase.PLAYING, state.getPhase());
        assertEquals("versus-hard", state.getLevelName());
        assertTrue(state.getBoardService().getBoard().isTarget('A'));
        assertTrue(state.getBoardService().getBoard().isTarget('B'));
        assertNotNull(state.getAiOpponent());
        assertEquals(8, state.getBoardService().getBoard().getVehicles().size());
    }

    @Test
    void aiWinsVersusWhenThePlayerDoesNotSolveInTime() {
        Board board = Board.builder().withBoardSize(6)
                .withTarget('A', Direction.RIGHT, 2)
                .withTarget('B', Direction.LEFT, 4)
                .addVehicle(new Vehicle('A', new Position(2, 0), 2, Orientation.HORIZONTAL))
                .addVehicle(new Vehicle('B', new Position(4, 2), 2, Orientation.HORIZONTAL))
                .build();
        BoardService service = new BoardService(board);
        AiStrategy strategy = (boardService, aiTarget, humanTarget) ->
                Optional.of(new Move(aiTarget, Direction.LEFT, 4));
        AiOpponent opponent = new AiOpponent(service, strategy);
        opponent.playNextMove();
        GameStateBuilder.start(state, service, opponent);
        CommandRegistry registry = new CommandRegistry();
        registry.register(new Exit());
        new GameEngine(state, registry, publisher, new Scanner("exit\n")).run();

        assertEquals(GamePhase.SOLVED, state.getPhase());
        assertTrue(anyMessageContains(GameEventType.GAME_ENDED, "Az AI nyert"));
        assertTrue(state.getAiOpponent().isSolved());
    }

    private static final class GameStateBuilder {
        private static void start(model.GameState state, BoardService service, AiOpponent opponent) {
            state.setPlayerName("Anna");
            state.setLevelName("versus");
            state.setBoardService(service);
            state.setAiOpponent(opponent);
            state.setPhase(GamePhase.PLAYING);
        }
    }
}