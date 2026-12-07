package command;

import java.util.EnumSet;
import java.util.Locale;
import java.util.regex.Matcher;
import model.GamePhase;
import model.GameState;

/** Starts a race against the AI on the selected level. */
public class VersusLevel extends Command {

    private final LevelStarter starter;

    public VersusLevel(LevelStarter starter) {
        super("versus", "versus\\s+([\\w-]+)", EnumSet.of(GamePhase.MENU, GamePhase.SOLVED));
        this.starter = starter;
    }

    @Override
    public String getSyntax() {
        return "versus <pálya>";
    }

    @Override
    public void apply(GameState state, Matcher matcher) {
        if (state.getPlayerName() == null) {
            throw new IllegalArgumentException("Előbb add meg a neved: name <játékosnév>");
        }
        starter.startVersus(state, matcher.group(1).toLowerCase(Locale.ROOT));
    }
}
