package command;

import event.GameEvent;
import event.GameEventPublisher;
import event.GameEventType;
import java.io.IOException;
import java.util.EnumSet;
import java.util.regex.Matcher;
import model.GamePhase;
import model.GameState;
import persistence.GameStore;

/** Saves the current game so it can be resumed later. */
public class SaveGame extends Command {

    private final GameStore gameStore;
    private final GameEventPublisher publisher;

    public SaveGame(GameStore gameStore, GameEventPublisher publisher) {
        super("save", "save", EnumSet.of(GamePhase.PLAYING));
        this.gameStore = gameStore;
        this.publisher = publisher;
    }

    @Override
    public void apply(GameState state, Matcher matcher) {
        try {
            gameStore.save(state);
            publisher.publish(new GameEvent(GameEventType.INFO, "A játékállás elmentve."));
        } catch (IOException e) {
            throw new IllegalStateException("A játékállás mentése nem sikerült: " + e.getMessage(), e);
        }
    }
}
