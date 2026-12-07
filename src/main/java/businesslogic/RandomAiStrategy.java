package businesslogic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import model.Move;
import model.Vehicle;

/** Randomly selects a movable vehicle, then one of its legal moves. */
public class RandomAiStrategy implements AiStrategy {

    private final Random random;

    public RandomAiStrategy(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("A véletlenszám-generátor nem lehet null.");
        }
        this.random = random;
    }

    @Override
    public Optional<Move> chooseMove(BoardService boardService, char aiTarget, char humanTarget) {
        List<Vehicle> vehicles = new ArrayList<>(boardService.getBoard().getVehicles());
        Collections.shuffle(vehicles, random);
        List<Move> legalMoves = boardService.determinePossibleMoves();
        for (Vehicle vehicle : vehicles) {
            if (vehicle.getId() == humanTarget) {
                continue;
            }
            List<Move> vehicleMoves = legalMoves.stream()
                    .filter(move -> move.getVehicleId() == vehicle.getId())
                    .filter(move -> !boardService.isWinningMove(move, humanTarget))
                    .toList();
            if (!vehicleMoves.isEmpty()) {
                return Optional.of(vehicleMoves.get(random.nextInt(vehicleMoves.size())));
            }
        }
        return Optional.empty();
    }
}
