package command;

import businesslogic.BoardService;
import businesslogic.AiOpponent;
import event.GameEvent;
import event.GameEventPublisher;
import event.GameEventType;
import java.util.EnumSet;
import java.util.Locale;
import java.util.regex.Matcher;
import model.Direction;
import model.GamePhase;
import model.GameState;
import model.Move;
import model.Position;

/** Egy jármű csúsztatása: move &lt;jármű&gt; &lt;up|down|left|right&gt; &lt;lépés&gt;. */
public class MoveVehicle extends Command {

    private final GameEventPublisher publisher;

    public MoveVehicle(GameEventPublisher publisher) {
        super("move", "move\\s+([a-z][0-9]*|[a-z])\\s+(up|down|left|right)\\s+(\\d{1,2})",
                EnumSet.of(GamePhase.PLAYING));
        this.publisher = publisher;
    }

    @Override
    public String getSyntax() {
        return "move <jármű|c3> <up|down|left|right> <lépés>";
    }

    /** @throws IllegalArgumentException ha a lépés szabálytalan (a GameEngine hibaüzenetként mutatja meg) */
    @Override
    public void apply(GameState state, Matcher matcher) {
        String vehicleOrPosition = matcher.group(1).toUpperCase(Locale.ROOT);
        char id;
        if (vehicleOrPosition.matches("[A-Z][0-9]+")) {
            Position position = Position.fromNotation(vehicleOrPosition);
            id = state.getBoardService().getBoard().getVehicles().stream()
                    .filter(vehicle -> vehicle.getCells().contains(position))
                    .map(model.Vehicle::getId)
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "A koordinátán nincs jármű: " + vehicleOrPosition.toLowerCase(Locale.ROOT)));
        } else {
            id = vehicleOrPosition.charAt(0);
        }
        if (state.getAiOpponent() != null && id == AiOpponent.AI_TARGET) {
            throw new IllegalArgumentException("A B célautót az AI vezeti.");
        }
        Direction direction = Direction.valueOf(matcher.group(2).toUpperCase(Locale.ROOT));
        int steps = Integer.parseInt(matcher.group(3));
        BoardService service = state.getBoardService();

        service.doMove(new Move(id, direction, steps));

        publisher.publish(new GameEvent(GameEventType.MOVE_DONE,
                "Lépés: " + id + " " + direction + " " + steps + " (összesen: " + service.getMoveCount() + ")\n"
                        + service.getBoardDisplay()));

        if (state.getAiOpponent() != null && !service.isSolved(AiOpponent.HUMAN_TARGET)) {
            Move aiMove = state.getAiOpponent().playNextMove();
            BoardService aiService = state.getAiOpponent().getBoardService();
            publisher.publish(new GameEvent(GameEventType.INFO,
                    "AI lépése: " + aiMove.getVehicleId() + " " + aiMove.getDirection() + " "
                            + aiMove.getSteps() + " (AI lépések: "
                            + state.getAiOpponent().getMoveCount() + ", összesen: " + aiService.getMoveCount() + ")\n"
                            + aiService.getBoardDisplay()));
        }
    }
}