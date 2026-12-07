package businesslogic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import model.Board;
import model.Move;
import model.Vehicle;
import org.junit.jupiter.api.Test;

/** Minden mellékelt pálya megoldható, és a legrövidebb megoldás hossza a fájlban jelzett érték. */
class LevelSolvabilityTest {

    private static final Map<String, Integer> OPTIMUM = Map.of(
            "beginner", 2, "easy", 6, "medium", 10, "hard", 13, "expert", 21, "versus", 1);

    /** Szélességi keresés: a legkevesebb lépés a megoldásig, vagy -1, ha nem megoldható. */
    private static int shortestSolution(Board start) {
        Map<SearchState, Integer> depth = new HashMap<>();
        Deque<SearchState> queue = new ArrayDeque<>();
        SearchState initial = new SearchState(start, Set.of());
        depth.put(initial, 0);
        queue.add(initial);
        while (!queue.isEmpty()) {
            SearchState current = queue.poll();
            BoardService service = new BoardService(current.board());
            if (current.board().hasExplicitTargetExits()
                    ? current.exitedTargets().contains('A') || current.exitedTargets().contains('B')
                    : service.isSolved()) {
                return depth.get(current);
            }
            for (Move move : service.determinePossibleMoves()) {
                Set<Character> exited = new HashSet<>(current.exitedTargets());
                Board next = current.board();
                if (service.isWinningMove(move, move.getVehicleId())) {
                    exited.add(move.getVehicleId());
                } else {
                    Vehicle vehicle = current.board().findVehicle(move.getVehicleId()).orElseThrow();
                    next = current.board().withVehicle(vehicle.moved(move.getDirection(), move.getSteps()));
                }
                SearchState nextState = new SearchState(next, Set.copyOf(exited));
                if (!depth.containsKey(nextState)) {
                    depth.put(nextState, depth.get(current) + 1);
                    queue.add(nextState);
                }
            }
        }

        return -1;
    }

    private record SearchState(Board board, Set<Character> exitedTargets) {
    }

    @Test
    void everyBundledLevelIsSolvableInTheRecordedNumberOfMoves() throws Exception {
        LevelService levels = LevelService.createDefault();

        assertEquals(OPTIMUM.keySet(), Set.copyOf(levels.getLevelNames()));
        for (String name : levels.getLevelNames()) {
            assertEquals(OPTIMUM.get(name).intValue(), shortestSolution(levels.loadLevel(name)), name);
        }
    }
}
