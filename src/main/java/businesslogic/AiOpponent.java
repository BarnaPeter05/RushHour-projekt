package businesslogic;

import java.util.List;
import model.Board;
import model.Move;

/** An AI opponent that independently follows a shortest solution to the same level. */
public class AiOpponent {

    private final BoardService boardService;
    private final List<Move> solution;
    private int nextMoveIndex;

    public AiOpponent(Board board) {
        this(board, 0);
    }

    public AiOpponent(Board board, int moveCount) {
        boardService = new BoardService(board, moveCount);
        solution = AiSolver.shortestSolution(board).orElseThrow(
                () -> new IllegalArgumentException("Az AI nem talál megoldást ehhez a pályához."));
    }

    public BoardService getBoardService() {
        return boardService;
    }

    public boolean isSolved() {
        return boardService.isSolved();
    }

    public int getSolutionLength() {
        return boardService.getMoveCount() + solution.size();
    }

    public Move playNextMove() {
        if (isSolved() || nextMoveIndex >= solution.size()) {
            throw new IllegalStateException("Az AI-nak nincs több lépése.");
        }
        Move move = solution.get(nextMoveIndex++);
        boardService.doMove(move);
        return move;
    }
}
