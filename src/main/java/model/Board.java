package model;

import config.GameConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A pálya változtathatatlan (immutable) pillanatképe: méret és járművek. Felépítése a Sudoku MapVO-t követi:
 * privát konstruktor, Builder és "with..." metódus az új példány előállításához.
 * A Builder ellenőrzi a szerkezeti szabályokat: a járművek a pályán belül vannak, nem ütköznek,
 * az azonosítók egyediek, és pontosan egy vízszintes piros autó van.
 */
public final class Board {

    private final int boardSize;
    private final List<Vehicle> vehicles;
    private final Map<Character, TargetExit> targetExits;
    private final boolean explicitTargetExits;

    private Board(Builder builder) {
        this.boardSize = builder.boardSize;
        this.vehicles = List.copyOf(builder.vehicles);
        this.targetExits = Map.copyOf(builder.targetExits);
        this.explicitTargetExits = builder.explicitTargetExits;
    }

    public static Builder builder() {
        return new Builder();
    }

    public int getBoardSize() {
        return boardSize;
    }

    /** Módosíthatatlan lista, a sorrend a felvétel sorrendje. */
    public List<Vehicle> getVehicles() {
        return vehicles;
    }

    public Optional<Vehicle> findVehicle(char id) {
        for (Vehicle vehicle : vehicles) {
            if (vehicle.getId() == id) {
                return Optional.of(vehicle);
            }
        }
        return Optional.empty();
    }

    /** A kijutó (piros) autó. A Builder garantálja, hogy van ilyen. */
    public Vehicle getRedCar() {
        return findVehicle(GameConfig.getInstance().getRedCarId()).orElseThrow();
    }

    public boolean isTarget(char id) {
        return targetExits.containsKey(id);
    }

    public Map<Character, TargetExit> getTargetExits() {
        return targetExits;
    }

    public boolean hasExplicitTargetExits() {
        return explicitTargetExits;
    }

    public TargetExit getTargetExit(char id) {
        TargetExit exit = targetExits.get(id);
        if (exit == null) {
            throw new IllegalArgumentException("A(z) " + id + " jármű nem célautó.");
        }
        return exit;
    }

    /** Új Board, amelyben az azonos azonosítójú jármű le van cserélve. A régi Board változatlan marad. */
    public Board withVehicle(Vehicle replacement) {
        List<Vehicle> updated = new ArrayList<>();
        boolean replaced = false;
        for (Vehicle vehicle : vehicles) {
            if (vehicle.getId() == replacement.getId()) {
                updated.add(replacement);
                replaced = true;
            } else {
                updated.add(vehicle);
            }
        }
        if (!replaced) {
            throw new IllegalArgumentException("Nincs ilyen jármű: " + replacement.getId());
        }
        Builder builder = builder().withBoardSize(boardSize).withVehicles(updated);
        builder.targetExits = new LinkedHashMap<>(targetExits);
        builder.explicitTargetExits = explicitTargetExits;
        return builder.build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Board board = (Board) o;
        return boardSize == board.boardSize && explicitTargetExits == board.explicitTargetExits
                && vehicles.equals(board.vehicles) && targetExits.equals(board.targetExits);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * (31 * boardSize + vehicles.hashCode()) + targetExits.hashCode())
                + Boolean.hashCode(explicitTargetExits);
    }

    /** Szöveges rajz: a járművek az azonosítójukkal, az üres mező ponttal jelenik meg, a kijárat a &gt; jel. */
    @Override
    public String toString() {
        return render(Set.of());
    }

    public String render(Set<Character> hiddenVehicleIds) {
        if (hiddenVehicleIds == null) {
            throw new IllegalArgumentException("Az elrejtendő járművek listája nem lehet null.");
        }
        char[][] grid = new char[boardSize][boardSize];
        boolean hasLeftExit = targetExits.values().stream().anyMatch(exit -> exit.direction() == Direction.LEFT);
        for (char[] row : grid) {
            Arrays.fill(row, '.');
        }
        for (Vehicle vehicle : vehicles) {
            if (hiddenVehicleIds.contains(vehicle.getId())) {
                continue;
            }
            for (Position cell : vehicle.getCells()) {
                grid[cell.getRow()][cell.getCol()] = vehicle.getId();
            }
        }
        StringBuilder sb = new StringBuilder("   ");
        if (hasLeftExit) {
            sb.append("  ");
        }
        for (int col = 0; col < boardSize; col++) {
            sb.append(String.format("%2d", col));
        }
        for (int row = 0; row < boardSize; row++) {
            StringBuilder line = new StringBuilder(String.format("%2d ", row));
            if (hasLeftExit) {
                line.append(hasExitAt(Direction.LEFT, row) ? '<' : ' ').append(' ');
            }
            for (int col = 0; col < boardSize; col++) {
                line.append(' ').append(grid[row][col]);
            }
            if (hasExitAt(Direction.RIGHT, row)) {
                line.append(" >");
            }
            sb.append('\n').append(line);
        }
        return sb.toString();
    }

    private boolean hasExitAt(Direction direction, int coordinate) {
        return targetExits.values().stream()
                .anyMatch(exit -> exit.direction() == direction && exit.coordinate() == coordinate);
    }

    public static final class Builder {

        private int boardSize;
        private List<Vehicle> vehicles = new ArrayList<>();
        private Map<Character, TargetExit> targetExits = new LinkedHashMap<>();
        private boolean explicitTargetExits;

        public Builder withBoardSize(int boardSize) {
            this.boardSize = boardSize;
            return this;
        }

        public Builder withVehicles(List<Vehicle> vehicles) {
            this.vehicles = vehicles == null ? null : new ArrayList<>(vehicles);
            return this;
        }

        public Builder withTarget(char id, Direction direction, int coordinate) {
            if (targetExits == null) {
                targetExits = new LinkedHashMap<>();
            }
            if (targetExits.putIfAbsent(id, new TargetExit(direction, coordinate)) != null) {
                throw new IllegalStateException("Kétszer megadott célautó: " + id);
            }
            explicitTargetExits = true;
            return this;
        }

        public Builder addVehicle(Vehicle vehicle) {
            if (vehicles == null) {
                vehicles = new ArrayList<>();
            }
            vehicles.add(vehicle);
            return this;
        }

        /** @throws IllegalStateException ha a pálya szerkezete szabálytalan */
        public Board build() {
            if (boardSize <= 0) {
                throw new IllegalStateException("A pályaméret pozitív kell legyen.");
            }
            if (vehicles == null || targetExits == null) {
                throw new IllegalStateException("A járművek és célkijáratok listája nem lehet null.");
            }
            addDefaultTargetIfNeeded();
            validateVehicles();
            validateTargets();
            return new Board(this);
        }

        private void addDefaultTargetIfNeeded() {
            if (!targetExits.isEmpty()) {
                return;
            }
            char redId = GameConfig.getInstance().getRedCarId();
            Vehicle red = vehicles.stream().filter(vehicle -> vehicle.getId() == redId).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Nincs piros autó (" + redId + ")."));
            targetExits.put(redId, new TargetExit(Direction.RIGHT, red.getPosition().getRow()));
        }

        private void validateVehicles() {
            Set<Character> ids = new HashSet<>();
            Set<Position> occupied = new HashSet<>();
            for (Vehicle vehicle : vehicles) {
                if (vehicle == null) {
                    throw new IllegalStateException("A jármű nem lehet null.");
                }
                if (!ids.add(vehicle.getId())) {
                    throw new IllegalStateException("Kétszer szereplő azonosító: " + vehicle.getId());
                }
                for (Position cell : vehicle.getCells()) {
                    if (cell.getRow() < 0 || cell.getRow() >= boardSize
                            || cell.getCol() < 0 || cell.getCol() >= boardSize) {
                        throw new IllegalStateException("A jármű kilóg a pályáról: " + vehicle);
                    }
                    if (!occupied.add(cell)) {
                        throw new IllegalStateException("Ütköző járművek a(z) " + cell + " mezőn.");
                    }
                }
            }
        }

        private void validateTargets() {
            for (Map.Entry<Character, TargetExit> entry : targetExits.entrySet()) {
                Vehicle target = vehicles.stream().filter(vehicle -> vehicle.getId() == entry.getKey())
                        .findFirst().orElseThrow(
                                () -> new IllegalStateException("Hiányzó célautó: " + entry.getKey()));
                TargetExit exit = entry.getValue();
                if ((target.getOrientation() == Orientation.HORIZONTAL) != exit.isHorizontal()) {
                    throw new IllegalStateException("A célautó iránya nem egyezik a kijárat irányával: "
                            + target.getId());
                }
                int lane = exit.isHorizontal()
                        ? target.getPosition().getRow() : target.getPosition().getCol();
                if (lane != exit.coordinate() || exit.coordinate() >= boardSize) {
                    throw new IllegalStateException("A célautó nincs a saját kijárata vonalában: " + target.getId());
                }
            }
        }
    }
}
