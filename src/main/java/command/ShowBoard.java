package command;

import businesslogic.BoardService;
import event.GameEvent;
import event.GameEventPublisher;
import event.GameEventType;
import java.util.EnumSet;
import java.util.regex.Matcher;
import model.GamePhase;
import model.GameState;

/** Kirajzolja az aktuális pályát, az eddigi lépések számát és a célt (mely járművek állnak az útban). */
public class ShowBoard extends Command {

    private final GameEventPublisher publisher;

    public ShowBoard(GameEventPublisher publisher) {
        super("board", "board", EnumSet.of(GamePhase.PLAYING, GamePhase.SOLVED));
        this.publisher = publisher;
    }

    @Override
    public void apply(GameState state, Matcher matcher) {
        BoardService service = state.getBoardService();
        String goal = state.getAiOpponent() == null
                ? service.describeGoal()
                : "Te: A autó kijárata. AI: B autó kijárata. AI-lépések: "
                        + state.getAiOpponent().getMoveCount();
        publisher.publish(new GameEvent(GameEventType.INFO, service.getBoardDisplay()
                + "\nLépések: " + service.getMoveCount() + "\n" + goal));
    }
}
