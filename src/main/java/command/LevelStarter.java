package command;

import businesslogic.AiOpponent;
import businesslogic.BoardService;
import businesslogic.LevelService;
import businesslogic.exception.MapParserException;
import businesslogic.exception.MapReaderException;
import businesslogic.exception.MapValidationException;
import event.GameEvent;
import event.GameEventPublisher;
import event.GameEventType;
import model.Board;
import model.GamePhase;
import model.GameState;

/** Közös logika a pálya (újra)indításához: a load és a restart parancs is ezt használja. */
public class LevelStarter {

    private final LevelService levelService;
    private final GameEventPublisher publisher;

    public LevelStarter(LevelService levelService, GameEventPublisher publisher) {
        this.levelService = levelService;
        this.publisher = publisher;
    }

    /** @throws IllegalArgumentException ha a pálya nem tölthető be */
    public void start(GameState state, String levelName) {
        start(state, levelName, false);
    }

    public void startVersus(GameState state, String levelName) {
        start(state, levelName, true);
    }

    private void start(GameState state, String levelName, boolean versus) {
        Board board = loadBoard(levelName);
        BoardService service = new BoardService(board);
        state.setBoardService(service);
        state.setAiOpponent(versus ? new AiOpponent(board) : null);
        state.setLevelName(levelName);
        state.setPhase(GamePhase.PLAYING);
        String message = "Pálya betöltve: " + levelName + "\n" + board + "\n" + service.describeGoal();
        if (versus) {
            message += "\nPlayer vs AI: a gép " + state.getAiOpponent().getSolutionLength()
                    + " lépéses megoldással indul.";
        }
        publisher.publish(new GameEvent(GameEventType.INFO, message));
    }

    private Board loadBoard(String levelName) {
        try {
            return levelService.loadLevel(levelName);
        } catch (MapReaderException | MapValidationException | MapParserException e) {
            throw new IllegalArgumentException("A(z) " + levelName + " pálya nem tölthető be: " + e.getMessage(), e);
        }
    }
}