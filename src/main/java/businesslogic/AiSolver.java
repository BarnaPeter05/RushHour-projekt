package businesslogic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import model.Board;
import model.Move;
import model.Vehicle;

/** Finds a shortest solution by breadth-first search. */
public final class AiSolver {

    private AiSolver() {
    }

    public static Optional<List<Move>> shortestSolution(Board start) {
        if (start == null) {
            throw new IllegalArgumentException("A pálya nem lehet null.");
        }

        Map<Board, PreviousMove> previousMoves = new HashMap<>();
        Deque<Board> queue = new ArrayDeque<>();
        previousMoves.put(start, null);
        queue.add(start);

        while (!queue.isEmpty()) {
            Board current = queue.removeFirst();
            if (new BoardService(current).isSolved()) {
                return Optional.of(buildSolution(current, previousMoves));
            }

            BoardService service = new BoardService(current);
            for (Move move : service.determinePossibleMoves()) {
                Vehicle vehicle = current.findVehicle(move.getVehicleId()).orElseThrow();
                Board next = current.withVehicle(vehicle.moved(move.getDirection(), move.getSteps()));
                if (!previousMoves.containsKey(next)) {
                    previousMoves.put(next, new PreviousMove(current, move));
                    queue.addLast(next);
                }
            }
        }
        return Optional.empty();
    }

    private static List<Move> buildSolution(Board solved, Map<Board, PreviousMove> previousMoves) {
        List<Move> reversed = new ArrayList<>();
        Board current = solved;
        PreviousMove previous = previousMoves.get(current);
        while (previous != null) {
            reversed.add(previous.move());
            current = previous.board();
            previous = previousMoves.get(current);
        }
        List<Move> solution = new ArrayList<>(reversed.size());
        for (int i = reversed.size() - 1; i >= 0; i--) {
            solution.add(reversed.get(i));
        }
        return List.copyOf(solution);
    }

    private record PreviousMove(Board board, Move move) {
    }
}
