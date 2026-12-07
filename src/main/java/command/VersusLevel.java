package command;

import java.util.EnumSet;
import java.util.Locale;
import java.util.regex.Matcher;
import model.GamePhase;
import model.GameState;
import event.GameEvent;
import event.GameEventPublisher;
import event.GameEventType;

/** Starts a race against the AI on the selected level. */
public class VersusLevel extends Command {

    private final LevelStarter starter;
    private final GameEventPublisher publisher;

    public VersusLevel(LevelStarter starter, GameEventPublisher publisher) {
        super("versus", "versus(?:\\s+(easy|medium|hard))?", EnumSet.of(GamePhase.MENU, GamePhase.SOLVED));
        this.starter = starter;
        this.publisher = publisher;
    }

    @Override
    public String getSyntax() {
        return "versus [easy|medium|hard]";
    }

    @Override
    public void apply(GameState state, Matcher matcher) {
        if (state.getPlayerName() == null) {
            throw new IllegalArgumentException("Előbb add meg a neved: name <játékosnév>");
        }
        String difficulty = matcher.group(1);
        if (difficulty == null) {
            publisher.publish(new GameEvent(GameEventType.INFO,
                    "Válassz nehézséget: versus easy, versus medium vagy versus hard."));
            return;
        }
        starter.startVersus(state, "versus-" + difficulty.toLowerCase(Locale.ROOT));
    }
}
