package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import businesslogic.BoardService;
import businesslogic.AiOpponent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import model.GamePhase;
import model.GameState;
import model.Direction;
import model.Move;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import testsupport.SampleBoards;

class FileGameStoreTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void savesAndRestoresGameBoardAndMoveCount() throws IOException {
        Path saveFile = temporaryDirectory.resolve("game.properties");
        FileGameStore store = new FileGameStore(saveFile);
        GameState state = new GameState();
        BoardService boardService = new BoardService(SampleBoards.sampleBoard());
        boardService.doMove(new Move('B', Direction.DOWN, 2));
        state.setPlayerName("Kiss Anna");
        state.setLevelName("sample");
        state.setBoardService(boardService);
        state.setPhase(GamePhase.PLAYING);

        store.save(state);
        GameState restored = store.load().orElseThrow();

        assertEquals("Kiss Anna", restored.getPlayerName());
        assertEquals("sample", restored.getLevelName());
        assertEquals(GamePhase.PLAYING, restored.getPhase());
        assertEquals(boardService.getBoard(), restored.getBoardService().getBoard());
        assertEquals(1, restored.getBoardService().getMoveCount());
    }

    @Test
    void missingSaveReturnsEmpty() throws IOException {
        FileGameStore store = new FileGameStore(temporaryDirectory.resolve("missing.properties"));

        assertTrue(store.load().isEmpty());
    }

    @Test
    void rejectsMalformedSave() throws IOException {
        Path saveFile = temporaryDirectory.resolve("invalid.properties");
        Files.writeString(saveFile, "version=unsupported");
        FileGameStore store = new FileGameStore(saveFile);

        assertThrows(IOException.class, store::load);
    }

    @Test
    void savingWithoutAnActiveGameIsRejected() {
        FileGameStore store = new FileGameStore(temporaryDirectory.resolve("game.properties"));

        assertThrows(IllegalArgumentException.class, () -> store.save(new GameState()));
        assertFalse(Files.exists(temporaryDirectory.resolve("game.properties")));
    }

    @Test
    void savesAndRestoresVersusMatchProgress() throws IOException {
        FileGameStore store = new FileGameStore(temporaryDirectory.resolve("versus.properties"));
        GameState state = new GameState();
        BoardService player = new BoardService(SampleBoards.sampleBoard());
        AiOpponent opponent = new AiOpponent(SampleBoards.sampleBoard());
        opponent.playNextMove();
        state.setPlayerName("Anna");
        state.setLevelName("sample");
        state.setBoardService(player);
        state.setAiOpponent(opponent);
        state.setPhase(GamePhase.PLAYING);

        store.save(state);
        GameState restored = store.load().orElseThrow();

        assertEquals(player.getBoard(), restored.getBoardService().getBoard());
        assertEquals(opponent.getBoardService().getBoard(), restored.getAiOpponent().getBoardService().getBoard());
        assertEquals(1, restored.getAiOpponent().getBoardService().getMoveCount());
        assertFalse(restored.getAiOpponent().isSolved());
    }
}
