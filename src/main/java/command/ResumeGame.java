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

/** Resumes the most recently saved game. */
public class ResumeGame extends Command {

    private final GameStore gameStore;
    private final GameEventPublisher publisher;

    public ResumeGame(GameStore gameStore, GameEventPublisher publisher) {
        super("resume", "resume", EnumSet.of(GamePhase.MENU));
        this.gameStore = gameStore;
        this.publisher = publisher;
    }

    @Override
    public void apply(GameState state, Matcher matcher) {
        try {
            GameState savedState = gameStore.load()
                    .orElseThrow(() -> new IllegalArgumentException("Nincs elmentett játékállás."));
            state.setPlayerName(savedState.getPlayerName());
            state.setLevelName(savedState.getLevelName());
            state.setBoardService(savedState.getBoardService());
            state.setAiOpponent(savedState.getAiOpponent());
            state.setPhase(savedState.getPhase());
            publisher.publish(new GameEvent(GameEventType.INFO,
                    "A mentett játék folytatódik.\n" + state.getBoardService().getBoard()
                            + "\nLépések: " + state.getBoardService().getMoveCount()));
        } catch (IOException e) {
            throw new IllegalStateException("A mentett játék betöltése nem sikerült: " + e.getMessage(), e);
        }
    }
}
