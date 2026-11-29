package command;

import businesslogic.LeaderboardService;
import businesslogic.LevelService;
import businesslogic.exception.MapReaderException;
import event.GameEvent;
import event.GameEventPublisher;
import event.GameEventType;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import model.GamePhase;
import model.GameState;
import persistence.Score;

/**
 * Kiírja a ranglistát. Pálya nélkül az aktuális pályáét, ha nincs aktuális pálya, akkor az összesét.
 * Minden fázisban elérhető.
 */
public class ShowLeaderboard extends Command {

    private final LeaderboardService leaderboard;
    private final LevelService levelService;
    private final GameEventPublisher publisher;

    public ShowLeaderboard(LeaderboardService leaderboard, LevelService levelService,
                           GameEventPublisher publisher) {
        super("leaderboard", "leaderboard(?:\\s+([\\w-]+))?", EnumSet.allOf(GamePhase.class));
        this.leaderboard = leaderboard;
        this.levelService = levelService;
        this.publisher = publisher;
    }

    @Override
    public String getSyntax() {
        return "leaderboard [pálya]";
    }

    @Override
    public void apply(GameState state, Matcher matcher) {
        List<String> blocks = new ArrayList<>();
        for (String level : levelsToShow(state, matcher.group(1))) {
            blocks.add(format(level, leaderboard.getTop(level)));
        }
        publisher.publish(new GameEvent(GameEventType.INFO, String.join("\n\n", blocks)));
    }

    private List<String> levelsToShow(GameState state, String argument) {
        try {
            List<String> all = levelService.getLevelNames();
            if (argument != null) {
                String name = argument.toLowerCase(Locale.ROOT);
                if (!all.contains(name)) {
                    throw new IllegalArgumentException("Nincs ilyen pálya: " + name);
                }
                return List.of(name);
            }
            return state.getLevelName() != null ? List.of(state.getLevelName()) : all;
        } catch (MapReaderException e) {
            throw new IllegalArgumentException("A pályák listája nem olvasható: " + e.getMessage(), e);
        }
    }

    private static String format(String level, List<Score> top) {
        StringBuilder text = new StringBuilder("Ranglista - " + level);
        if (top.isEmpty()) {
            text.append("\n  Még nincs eredmény.");
        }
        for (int i = 0; i < top.size(); i++) {
            Score score = top.get(i);
            text.append(String.format("%n%2d. %s - %d lépés", i + 1, score.player(), score.moves()));
        }
        return text.toString();
    }
}
