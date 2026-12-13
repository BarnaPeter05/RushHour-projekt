package model;

import java.util.Locale;
import java.util.Objects;

/** Egy mező helye a pályán (sor, oszlop). Immutable value object. */
public final class Position {

    private final int row;
    private final int col;

    public Position(int row, int col) {
        this.row = row;
        this.col = col;
    }

    /** Az adott pozícióból egy lépés a megadott irányba. */
    public Position(Position from, Direction direction) {
        this(from, direction, 1);
    }

    /** Az adott pozícióból a megadott számú lépés a megadott irányba. */
    public Position(Position from, Direction direction, int steps) {
        this(from.row + direction.getRowStep() * steps, from.col + direction.getColStep() * steps);
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    /** "A1" jellegű, 1-től kezdődő sor- és betűalapú koordináta. */
    public String toNotation() {
        int letters = getCol();
        StringBuilder columns = new StringBuilder();
        do {
            columns.insert(0, (char) ('a' + letters % 26));
            letters = letters / 26 - 1;
        } while (letters >= 0);
        return columns.toString() + (getRow() + 1);
    }

    /** A "b3" jelölést belső (0-tól kezdődő) sor/oszlop pozícióvá alakítja. */
    public static Position fromNotation(String notation) {
        if (notation == null) {
            throw new IllegalArgumentException("A koordináta nem lehet null.");
        }
        String text = notation.trim().toLowerCase(Locale.ROOT);
        int split = 0;
        while (split < text.length() && text.charAt(split) >= 'a' && text.charAt(split) <= 'z') {
            split++;
        }
        if (split == 0 || split == text.length()) {
            throw new IllegalArgumentException("Hibás koordináta: " + notation);
        }
        int col = 0;
        for (int i = 0; i < split; i++) {
            col = col * 26 + text.charAt(i) - 'a' + 1;
        }
        try {
            int row = Integer.parseInt(text.substring(split));
            if (row < 1) {
                throw new IllegalArgumentException("Hibás koordináta: " + notation);
            }
            return new Position(row - 1, col - 1);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Hibás koordináta: " + notation);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Position other = (Position) o;
        return row == other.row && col == other.col;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }

    @Override
    public String toString() {
        return "(" + row + "," + col + ")";
    }
}