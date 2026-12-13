package businesslogic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import model.Board;
import model.Direction;
import model.Move;
import model.Orientation;
import model.Position;
import model.Vehicle;

/**
 * A játékszabályok: lehetséges lépések, lépés végrehajtása, győzelem. A Board immutable, ezért minden
 * lépés új Boardot hoz létre, és a {@code board} mezőt cseréli le.
 */
public class BoardService {

    private Board board;
    private int moveCount = 0;
    private final Set<Character> exitedTargets = new HashSet<>();

    public BoardService(Board board) {
        this(board, 0);
    }

    public BoardService(Board board, int moveCount) {
        if (board == null) {
            throw new IllegalArgumentException("A pálya nem lehet null.");
        }
        if (moveCount < 0) {
            throw new IllegalArgumentException("A lépésszám nem lehet negatív.");
        }
        this.board = board;
        this.moveCount = moveCount;
    }

    public Board getBoard() {
        return board;
    }

    public String getBoardDisplay() {
        Set<Character> hiddenVehicles = new HashSet<>(exitedTargets);
        if (!board.hasExplicitTargetExits() && isSolved()) {
            hiddenVehicles.add(board.getRedCar().getId());
        }
        return board.render(hiddenVehicles);
    }

    /** Eddig megtett lépések száma (egy csúsztatás egy lépés, a távolságtól függetlenül). */
    public int getMoveCount() {
        return moveCount;
    }

    /** A piros autó elérte a jobb oldali kijáratot. */
    public boolean isSolved() {
        Vehicle red = board.getRedCar();
        return red.getPosition().getCol() + red.getLength() - 1 == board.getBoardCols() - 1;
    }

    public boolean isSolved(char targetId) {
        return exitedTargets.contains(targetId);
    }

    public boolean isWinningMove(Move move, char targetId) {
        return move != null && move.getVehicleId() == targetId
                && board.isTarget(targetId) && isExitMove(move);
    }

    /**
     * Minden szabályos csúsztatás: minden jármű a saját tengelye mentén, minden irányban 1, 2, ... mezőt,
     * amíg a pálya széle vagy másik jármű útját nem állja.
     */
    public List<Move> determinePossibleMoves() {
        List<Move> moves = new ArrayList<>();
        for (Vehicle vehicle : board.getVehicles()) {
            if (exitedTargets.contains(vehicle.getId())) {
                continue;
            }
            for (Direction direction : directionsOf(vehicle)) {
                int steps = 1;
                while (canSlide(vehicle, direction, steps)) {
                    moves.add(new Move(vehicle.getId(), direction, steps));
                    steps++;
                }
                if (board.hasExplicitTargetExits() && board.isTarget(vehicle.getId())
                        && board.getTargetExit(vehicle.getId()).direction() == direction) {
                    int exitSteps = stepsToExit(vehicle, direction);
                    Move exitMove = new Move(vehicle.getId(), direction, exitSteps);
                    if (canExit(vehicle, direction, exitSteps)) {
                        moves.add(exitMove);
                    }
                }
            }
        }
        return moves;
    }

    /**
     * Végrehajt egy lépést: új Board készül (a régi változatlan marad), és a {@code board} mező cserélődik.
     *
     * @throws IllegalArgumentException ha a lépés null, nincs ilyen jármű, vagy a lépés szabálytalan
     */
    public void doMove(Move move) {
        if (move == null) {
            throw new IllegalArgumentException("A lépés nem lehet null.");
        }
        Vehicle vehicle = board.findVehicle(move.getVehicleId())
                .orElseThrow(() -> new IllegalArgumentException("Nincs ilyen jármű: " + move.getVehicleId()));
        if (!determinePossibleMoves().contains(move)) {
            throw new IllegalArgumentException("Szabálytalan lépés: " + move);
        }
        if (isExitMove(move)) {
            exitedTargets.add(vehicle.getId());
        } else {
            board = board.withVehicle(vehicle.moved(move.getDirection(), move.getSteps()));
        }
        moveCount++;
    }

    /** A piros autó útjában álló járművek azonosítói, balról jobbra (a kijárat felé haladva). */
    public List<Character> findBlockingVehicles() {
        Vehicle red = board.getRedCar();
        int row = red.getPosition().getRow();
        List<Character> blockers = new ArrayList<>();
        for (int col = red.getPosition().getCol() + red.getLength(); col < board.getBoardCols(); col++) {
            Position cell = new Position(row, col);
            for (Vehicle vehicle : board.getVehicles()) {
                if (vehicle.getCells().contains(cell) && !blockers.contains(vehicle.getId())) {
                    blockers.add(vehicle.getId());
                }
            }
        }
        return blockers;
    }

    /** A játékos számára: melyik járművet kell kijuttatni, és mely járművek állnak most az útjában. */
    public String describeGoal() {
        Vehicle red = board.getRedCar();
        String goal = "Cél: juttasd ki a(z) " + red.getId() + " (piros) autót a jobb oldali kijáraton ("
                + red.getPosition().getRow() + ". sor).";
        List<Character> blockers = findBlockingVehicles();
        if (blockers.isEmpty()) {
            return goal + "\nAz út szabad.";
        }
        StringBuilder names = new StringBuilder();
        for (char blocker : blockers) {
            if (names.length() > 0) {
                names.append(", ");
            }
            names.append(blocker);
        }
        return goal + "\nÚtban áll: " + names + ".";
    }

    /** A pályán belül van-e a pozíció. (Csomag-szintű a teszteléshez.) */
    boolean fits(Position p) {
        return p.getRow() >= 0 && p.getRow() < board.getBoardRows()
                && p.getCol() >= 0 && p.getCol() < board.getBoardCols();
    }

    /** A pályán belüli, és egyetlen jármű sem fedi. (Csomag-szintű a teszteléshez.) */
    boolean isFree(Position p) {
        if (!fits(p)) {
            return false;
        }
        for (Vehicle vehicle : board.getVehicles()) {
            if (vehicle.getCells().contains(p)) {
                return false;
            }
        }
        return true;
    }

    private static List<Direction> directionsOf(Vehicle vehicle) {
        return vehicle.getOrientation() == Orientation.HORIZONTAL
                ? List.of(Direction.LEFT, Direction.RIGHT)
                : List.of(Direction.UP, Direction.DOWN);
    }

    /** A teljes út szabad, ha a csúsztatás minden közbülső (kisebb) lépése is szabályos volt. */
    private boolean canSlide(Vehicle vehicle, Direction direction, int steps) {
        List<Position> ownCells = vehicle.getCells();
        for (Position cell : vehicle.moved(direction, steps).getCells()) {
            if (!isFree(cell) && !ownCells.contains(cell)) {
                return false;
            }
        }
        return true;
    }

    private boolean isExitMove(Move move) {
        Vehicle vehicle = board.findVehicle(move.getVehicleId()).orElse(null);
        if (vehicle == null || !board.isTarget(vehicle.getId())) {
            return false;
        }
        Direction exitDirection = board.getTargetExit(vehicle.getId()).direction();
        return move.getDirection() == exitDirection
                && move.getSteps() == stepsToExit(vehicle, exitDirection)
                && canExit(vehicle, exitDirection, move.getSteps());
    }

    private int stepsToExit(Vehicle vehicle, Direction direction) {
        return switch (direction) {
            case RIGHT -> board.getBoardCols() - vehicle.getPosition().getCol();
            case LEFT -> vehicle.getPosition().getCol() + vehicle.getLength();
            case DOWN -> board.getBoardRows() - vehicle.getPosition().getRow();
            case UP -> vehicle.getPosition().getRow() + vehicle.getLength();
        };
    }

    private boolean canExit(Vehicle vehicle, Direction direction, int steps) {
        List<Position> ownCells = vehicle.getCells();
        for (int step = 1; step <= steps; step++) {
            for (Position cell : vehicle.moved(direction, step).getCells()) {
                if (ownCells.contains(cell) || !fits(cell)) {
                    continue;
                }
                if (!isFree(cell)) {
                    return false;
                }
            }
        }
        return true;
    }
}
