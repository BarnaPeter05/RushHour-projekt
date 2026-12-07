package command;

import businesslogic.BoardService;
import businesslogic.AiOpponent;
import event.GameEvent;
import event.GameEventPublisher;
import event.GameEventType;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.stream.Collectors;
import model.GamePhase;
import model.GameState;

/**
 * A parancssoros főciklus (REPL). Minden körben kiírja az elérhető parancsokat, beolvas egy sort,
 * megkeresi az elsőt, amelyre a szintaxis és a fázis is illik, és végrehajtja.
 */
public class GameEngine implements Runnable {

    private final GameState state;
    private final CommandRegistry registry;
    private final GameEventPublisher publisher;
    private final Scanner scanner;
    private final GameEndListener gameEndListener;

    public GameEngine(GameState state, CommandRegistry registry, GameEventPublisher publisher, Scanner scanner) {
        this(state, registry, publisher, scanner, (player, level, moves) -> { });
    }

    /** A gameEndListener minden megoldott játék után meghívódik (pl. az eredmény rögzítésére). */
    public GameEngine(GameState state, CommandRegistry registry, GameEventPublisher publisher, Scanner scanner,
                      GameEndListener gameEndListener) {
        this.state = state;
        this.registry = registry;
        this.publisher = publisher;
        this.scanner = scanner;
        this.gameEndListener = gameEndListener;
    }

    @Override
    public void run() {
        while (!state.isExitRequested()) {
            showAvailableCommands();
            if (scanner.hasNextLine()) {
                handle(scanner.nextLine());
            } else {
                state.setExitRequested(true);
            }
        }
        publish(GameEventType.INFO, "Kilépés.");
    }

    private void showAvailableCommands() {
        List<Command> available = registry.getAvailableCommands(state.getPhase());
        String names = available.stream().map(Command::getSyntax).collect(Collectors.joining(", "));
        publish(GameEventType.INFO, "Elérhető parancsok: " + names);
    }

    private void handle(String line) {
        String input = line.trim();
        if (input.isEmpty()) {
            return;
        }
        Optional<CommandRegistry.Match> match = registry.find(input, state.getPhase());
        if (match.isPresent()) {
            execute(match.get());
        } else {
            reportUnavailable(input);
        }
    }

    private void execute(CommandRegistry.Match match) {
        try {
            match.command().apply(state, match.matcher());
        } catch (IllegalArgumentException | IllegalStateException e) {
            publish(GameEventType.INVALID_MOVE, e.getMessage());
        } catch (RuntimeException e) {
            publish(GameEventType.ERROR, "Váratlan hiba: " + e.getMessage());
        }
        checkGameEnd();
    }

    /** Ha a piros autó kijutott, a játék véget ér: PLAYING után SOLVED fázis következik. */
    private void checkGameEnd() {
        BoardService service = state.getBoardService();
        if (state.getPhase() != GamePhase.PLAYING || service == null) {
            return;
        }
        if (state.getAiOpponent() != null && service.isSolved(AiOpponent.HUMAN_TARGET)) {
            state.setPhase(GamePhase.SOLVED);
            publish(GameEventType.GAME_ENDED, "Gratulálok, " + state.getPlayerName()
                    + "! Kijuttattad az A célautót " + service.getMoveCount() + " összlépés után.");
            notifyGameEnd(service);
        } else if (state.getAiOpponent() != null && state.getAiOpponent().isSolved()) {
            state.setPhase(GamePhase.SOLVED);
            publish(GameEventType.GAME_ENDED, "Az AI nyert! A B célautó kijutott "
                    + state.getAiOpponent().getMoveCount() + " AI-lépésből.");
        } else if (state.getAiOpponent() == null && service.isSolved()) {
            state.setPhase(GamePhase.SOLVED);
            publish(GameEventType.GAME_ENDED, "Gratulálok, " + state.getPlayerName() + "! A(z) "
                    + state.getLevelName() + " pályát " + service.getMoveCount() + " lépésből oldottad meg.");
            notifyGameEnd(service);
        }
    }

    /** Az eredmény rögzítésének hibája nem állíthatja meg a játékot: hibaeseményként jelenik meg. */
    private void notifyGameEnd(BoardService service) {
        try {
            gameEndListener.onGameSolved(state.getPlayerName(), state.getLevelName(), service.getMoveCount());
        } catch (RuntimeException e) {
            publish(GameEventType.ERROR, "Az eredmény mentése nem sikerült: " + e.getMessage());
        }
    }

    private void reportUnavailable(String input) {
        if (registry.matchesInAnyPhase(input)) {
            publish(GameEventType.INVALID_COMMAND,
                    "A(z) " + input + " parancs most nem érhető el (" + state.getPhase() + ").");
        } else {
            publish(GameEventType.INVALID_COMMAND,
                    "Ismeretlen parancs: " + input + ". A parancsok listája: help");
        }
    }

    private void publish(GameEventType type, String message) {
        publisher.publish(new GameEvent(type, message));
    }
}
