package command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import businesslogic.BoardService;
import event.GameEventType;
import java.io.IOException;
import java.util.Optional;
import model.GamePhase;
import model.GameState;
import model.Position;
import org.junit.jupiter.api.Test;
import persistence.GameStore;
import testsupport.CommandTestBase;
import testsupport.SampleBoards;

class GameCommandsTest extends CommandTestBase {

    private void startSampleGame() {
        state.setPhase(GamePhase.PLAYING);
        state.setPlayerName("Anna");
        state.setLevelName("sample");
        state.setBoardService(new BoardService(SampleBoards.sampleBoard()));
    }

    private Position positionOf(char vehicleId) {
        return state.getBoardService().getBoard().findVehicle(vehicleId).orElseThrow().getPosition();
    }

    @Test
    void setNameStoresTheTrimmedName() {
        run(new SetName(publisher), "name    Kiss Anna  ");

        assertEquals("Kiss Anna", state.getPlayerName());
        assertTrue(anyMessageContains(GameEventType.INFO, "Üdv, Kiss Anna!"));
    }

    @Test
    void setNameRejectsTooLongNames() {
        SetName command = new SetName(publisher);

        assertThrows(IllegalArgumentException.class, () -> run(command, "name " + "a".repeat(21)));
        assertNull(state.getPlayerName());
    }

    @Test
    void setNameNeedsAnArgumentAndIsAvailableWhilePlaying() {
        SetName command = new SetName(publisher);

        assertFalse(command.match("name").matches());
        assertFalse(command.match("name   ").matches());
        assertTrue(command.isApplicableInPhase(GamePhase.MENU));
        assertTrue(command.isApplicableInPhase(GamePhase.PLAYING));
        assertEquals("name <játékosnév>", command.getSyntax());
    }

    @Test
    void showBoardPublishesBoardAndMoveCount() {
        startSampleGame();

        run(new ShowBoard(publisher), "board");

        assertTrue(anyMessageContains(GameEventType.INFO, "Lépések: 0"));
        assertTrue(anyMessageContains(GameEventType.INFO, "X X"));
    }

    @Test
    void listMovesPublishesAllPossibleMoves() {
        startSampleGame();

        run(new ListMoves(publisher), "moves");

        assertTrue(anyMessageContains(GameEventType.INFO, "Lehetséges lépések: X RIGHT 1, B UP 1"));
    }

    @Test
    void moveVehicleSlidesTheVehicle() {
        startSampleGame();

        run(new MoveVehicle(publisher), "move B down 2");

        assertEquals(new Position(3, 3), positionOf('B'));
        assertEquals(1, state.getBoardService().getMoveCount());
        assertTrue(anyMessageContains(GameEventType.MOVE_DONE, "B DOWN 2 (összesen: 1)"));
    }

    @Test
    void moveVehicleIgnoresCase() {
        startSampleGame();

        run(new MoveVehicle(publisher), "MOVE b Down 1");

        assertEquals(new Position(2, 3), positionOf('B'));
    }

    @Test
    void illegalMovesAreRejectedAndChangeNothing() {
        startSampleGame();
        MoveVehicle move = new MoveVehicle(publisher);

        assertThrows(IllegalArgumentException.class, () -> run(move, "move X right 3"));
        assertThrows(IllegalArgumentException.class, () -> run(move, "move X up 1"));
        assertThrows(IllegalArgumentException.class, () -> run(move, "move Z up 1"));
        assertThrows(IllegalArgumentException.class, () -> run(move, "move B down 0"));
        assertEquals(0, state.getBoardService().getMoveCount());
        assertEquals(0, count(GameEventType.MOVE_DONE));
    }

    @Test
    void moveSyntaxIsChecked() {
        MoveVehicle move = new MoveVehicle(publisher);

        assertTrue(move.match("move B down 2").matches());
        assertFalse(move.match("move 5 down 2").matches());
        assertFalse(move.match("move B sideways 2").matches());
        assertFalse(move.match("move B down 100").matches());
        assertFalse(move.match("move B down").matches());
    }

    @Test
    void gameCommandsAreOnlyAvailableWhilePlaying() {
        MoveVehicle move = new MoveVehicle(publisher);
        ListMoves moves = new ListMoves(publisher);
        ShowBoard board = new ShowBoard(publisher);

        assertTrue(move.isApplicableInPhase(GamePhase.PLAYING));
        assertFalse(move.isApplicableInPhase(GamePhase.MENU));
        assertFalse(move.isApplicableInPhase(GamePhase.SOLVED));
        assertTrue(moves.isApplicableInPhase(GamePhase.PLAYING));
        assertFalse(moves.isApplicableInPhase(GamePhase.SOLVED));
        assertTrue(board.isApplicableInPhase(GamePhase.SOLVED));
        assertFalse(board.isApplicableInPhase(GamePhase.MENU));
    }

    @Test
    void saveGamePersistsThePlayingState() throws IOException {
        startSampleGame();
        GameStore store = mock(GameStore.class);

        run(new SaveGame(store, publisher), "save");

        verify(store).save(state);
        assertTrue(anyMessageContains(GameEventType.INFO, "A játékállás elmentve."));
    }

    @Test
    void saveGameWrapsIoFailure() throws IOException {
        startSampleGame();
        GameStore store = mock(GameStore.class);
        IOException failure = new IOException("disk");
        doThrow(failure).when(store).save(state);

        SaveGame save = new SaveGame(store, publisher);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> run(save, "save"));

        assertTrue(error.getMessage().contains("A játékállás mentése nem sikerült"));
        assertEquals(failure, error.getCause());
    }

    @Test
    void resumeGameRestoresTheSavedState() throws IOException {
        GameState saved = new GameState();
        saved.setPlayerName("Bela");
        saved.setLevelName("hard");
        saved.setBoardService(new BoardService(SampleBoards.sampleBoard()));
        saved.setPhase(GamePhase.PLAYING);
        GameStore store = mock(GameStore.class);
        when(store.load()).thenReturn(Optional.of(saved));

        run(new ResumeGame(store, publisher), "resume");

        assertEquals("Bela", state.getPlayerName());
        assertEquals("hard", state.getLevelName());
        assertEquals(GamePhase.PLAYING, state.getPhase());
        assertEquals(saved.getBoardService().getBoard(), state.getBoardService().getBoard());
        assertTrue(anyMessageContains(GameEventType.INFO, "A mentett játék folytatódik."));
    }

    @Test
    void resumeGameRejectsMissingSave() throws IOException {
        GameStore store = mock(GameStore.class);
        when(store.load()).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> run(new ResumeGame(store, publisher), "resume"));
    }

    @Test
    void resumeGameWrapsIoFailure() throws IOException {
        GameStore store = mock(GameStore.class);
        when(store.load()).thenThrow(new IOException("disk"));

        ResumeGame resume = new ResumeGame(store, publisher);
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> run(resume, "resume"));

        assertTrue(error.getMessage().contains("A mentett játék betöltése nem sikerült"));
        assertTrue(error.getCause() instanceof IOException);
    }
}

