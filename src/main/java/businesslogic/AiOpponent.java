package businesslogic;

import java.util.Random;
import model.Move;

/** AI player that takes one turn on the same board as the human player. */
public class AiOpponent {

    public static final char HUMAN_TARGET = 'A';
    public static final char AI_TARGET = 'B';

    private final BoardService boardService;
    private final AiStrategy strategy;
    private int moveCount;

    public AiOpponent(BoardService boardService, AiStrategy strategy) {
        if (boardService == null || strategy == null) {
            throw new IllegalArgumentException("A játékszabályok és az AI-stratégia nem lehet null.");
        }
        this.boardService = boardService;
        this.strategy = strategy;
    }

    public static AiOpponent random(BoardService boardService) {
        return new AiOpponent(boardService, new RandomAiStrategy(new Random()));
    }

    public BoardService getBoardService() {
        return boardService;
    }

    public boolean isSolved() {
        return boardService.isSolved(AI_TARGET);
    }

    public int getMoveCount() {
        return moveCount;
    }

    public void setMoveCount(int moveCount) {
        if (moveCount < 0) {
            throw new IllegalArgumentException("Az AI lépésszáma nem lehet negatív.");
        }
        this.moveCount = moveCount;
    }

    public Move playNextMove() {
        if (isSolved()) {
            throw new IllegalStateException("Az AI már kijuttatta a célautóját.");
        }
        Move move = strategy.chooseMove(boardService, AI_TARGET, HUMAN_TARGET)
                .orElseThrow(() -> new IllegalStateException("Az AI nem talált szabályos lépést."));
        boardService.doMove(move);
        moveCount++;
        return move;
    }
}
