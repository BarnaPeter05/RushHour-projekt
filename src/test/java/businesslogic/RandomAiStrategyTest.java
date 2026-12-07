package businesslogic;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;
import model.Board;
import model.Direction;
import model.Orientation;
import model.Position;
import model.Vehicle;
import org.junit.jupiter.api.Test;

class RandomAiStrategyTest {

    @Test
    void seededAiAlwaysReturnsAndExecutesALegalMove() {
        Board board = Board.builder().withBoardSize(6)
                .withTarget('A', Direction.RIGHT, 2)
                .withTarget('B', Direction.LEFT, 4)
                .addVehicle(new Vehicle('A', new Position(2, 0), 2, Orientation.HORIZONTAL))
                .addVehicle(new Vehicle('B', new Position(4, 2), 2, Orientation.HORIZONTAL))
                .addVehicle(new Vehicle('C', new Position(0, 0), 2, Orientation.HORIZONTAL))
                .build();
        BoardService service = new BoardService(board);
        RandomAiStrategy strategy = new RandomAiStrategy(new Random(25));

        var move = strategy.chooseMove(service, 'B', 'A').orElseThrow();

        assertTrue(service.determinePossibleMoves().contains(move));
        assertFalse(service.isWinningMove(move, 'A'));
        service.doMove(move);
        assertEquals(1, service.getMoveCount());
    }

    @Test
    void rejectsANullRandomGenerator() {
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class, () -> new RandomAiStrategy(null));
    }
}
