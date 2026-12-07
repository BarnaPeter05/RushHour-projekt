package businesslogic;

import java.util.Optional;
import model.Move;

/** Chooses one legal move for the AI on the shared board. */
@FunctionalInterface
public interface AiStrategy {

    Optional<Move> chooseMove(BoardService boardService, char aiTarget, char humanTarget);
}
