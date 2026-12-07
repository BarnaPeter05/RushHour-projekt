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
        if (versus) {
            if (!board.isTarget(AiOpponent.HUMAN_TARGET) || !board.isTarget(AiOpponent.AI_TARGET)) {
                throw new IllegalArgumentException("A Player vs AI pályán A és B célautót, mindkettőhöz "
                        + "saját kijárattal kell megadni.");
            }
            state.setAiOpponent(AiOpponent.random(service));
        } else {
            state.setAiOpponent(null);
        }
        state.setLevelName(levelName);
        state.setPhase(GamePhase.PLAYING);
        String message = "Pálya betöltve: " + levelName + "\n" + board;
        if (versus) {
            message += "\nPlayer vs AI: te vezeted az A autót, az AI a B autót. "
                    + "Te lépsz először, utána felváltva következtek.";
        } else {
            message += "\n" + service.describeGoal();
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