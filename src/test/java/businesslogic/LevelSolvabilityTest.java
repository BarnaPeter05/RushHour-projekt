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

    private static final Map<String, Integer> OPTIMUM =
            Map.of("beginner", 2, "easy", 6, "medium", 10, "hard", 13, "expert", 21);
    private static final Map<String, Map<Character, Integer>> VERSUS_OPTIMUM = Map.of(
            "versus-easy", Map.of('A', 2, 'B', 2),
            "versus-medium", Map.of('A', 3, 'B', 2),
            "versus-hard", Map.of('A', 5, 'B', 10));

    /** Szélességi keresés: a legkevesebb lépés a megoldásig, vagy -1, ha nem megoldható. */
    private static int shortestSolution(Board start, char targetId) {
        Map<SearchState, Integer> depth = new HashMap<>();
        Deque<SearchState> queue = new ArrayDeque<>();
        SearchState initial = new SearchState(start, Set.of());
        depth.put(initial, 0);
        queue.add(initial);
        while (!queue.isEmpty()) {
            SearchState current = queue.poll();
            BoardService service = new BoardService(current.board());
            if (targetId == '\0' ? service.isSolved() : current.exitedTargets().contains(targetId)) {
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

        Set<String> expectedLevels = new HashSet<>(OPTIMUM.keySet());
        expectedLevels.addAll(VERSUS_OPTIMUM.keySet());
        assertEquals(expectedLevels, Set.copyOf(levels.getLevelNames()));
        for (Map.Entry<String, Integer> entry : OPTIMUM.entrySet()) {
            assertEquals(entry.getValue().intValue(), shortestSolution(levels.loadLevel(entry.getKey()), '\0'),
                    entry.getKey());
        }
        for (Map.Entry<String, Map<Character, Integer>> level : VERSUS_OPTIMUM.entrySet()) {
            Board board = levels.loadLevel(level.getKey());
            for (Map.Entry<Character, Integer> target : level.getValue().entrySet()) {
                assertEquals(target.getValue().intValue(), shortestSolution(board, target.getKey()),
                        level.getKey() + " target " + target.getKey());
            }
        }
    }
}
