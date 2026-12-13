package businesslogic.map.parser;

import businesslogic.exception.MapParserException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.Board;
import model.Direction;
import model.Orientation;
import model.Position;
import model.TargetExit;
import model.Vehicle;

/**
 * A pályafájl sorait Boarddá alakítja. A formátum: size x size jel, a betű egy jármű mezője,
 * a pont az üres mező. A szóközök, az üres sorok és a # kezdetű megjegyzés-sorok nem számítanak.
 */
public class MapParser {

    private static final char EMPTY = '.';
    private static final Pattern TARGET_DIRECTIVE =
            Pattern.compile("#\\s*target\\s+([A-Za-z])\\s+(UP|DOWN|LEFT|RIGHT)\\s+(\\d+)",
                    Pattern.CASE_INSENSITIVE);

    private final int rows;
    private final int cols;

    public MapParser(int size) {
        this(size, size);
    }

    public MapParser(int rows, int cols) {
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("A pálya mérete pozitív kell legyen.");
        }
        this.rows = rows;
        this.cols = cols;
    }

    /** @throws MapParserException ha a szöveg nem értelmezhető pályaként */
    public Board parseMap(List<String> rawMap) {
        List<String> rows = cleanRows(rawMap);
        Map<Character, TargetExit> exits = parseTargetExits(rawMap);
        if (rows.size() != this.rows) {
            throw new MapParserException("A pálya " + this.rows + " sorból áll, de " + rows.size() + " sor van.");
        }
        Map<Character, List<Position>> cellsById = new LinkedHashMap<>();
        for (int row = 0; row < this.rows; row++) {
            String line = rows.get(row);
            if (line.length() != cols) {
                throw new MapParserException("A(z) " + row + ". sor " + line.length()
                        + " mezőből áll, de " + cols + " kell.");
            }
            for (int col = 0; col < cols; col++) {
                char symbol = line.charAt(col);
                if (symbol != EMPTY) {
                    if (!Character.isLetter(symbol)) {
                        throw new MapParserException("Érvénytelen jel a(z) " + new Position(row, col)
                                + " mezőn: " + symbol);
                    }
                    cellsById.computeIfAbsent(symbol, key -> new ArrayList<>()).add(new Position(row, col));
                }
            }
        }
        Board.Builder builder = Board.builder().withBoardDimensions(this.rows, this.cols);
        exits.forEach((id, exit) -> builder.withTarget(id, exit.direction(), exit.coordinate()));
        for (Map.Entry<Character, List<Position>> entry : cellsById.entrySet()) {
            builder.addVehicle(toVehicle(entry.getKey(), entry.getValue()));
        }
        try {
            return builder.build();
        } catch (IllegalStateException e) {
            throw new MapParserException(e.getMessage());
        }
    }

    private static Map<Character, TargetExit> parseTargetExits(List<String> rawMap) {
        Map<Character, TargetExit> exits = new LinkedHashMap<>();
        for (String line : rawMap) {
            String stripped = line.strip();
            if (!stripped.toLowerCase(Locale.ROOT).startsWith("# target")) {
                continue;
            }
            Matcher matcher = TARGET_DIRECTIVE.matcher(stripped);
            if (!matcher.matches()) {
                throw new MapParserException("Hibás célkijárat-megadási sor: " + stripped);
            }
            char id = Character.toUpperCase(matcher.group(1).charAt(0));
            try {
                TargetExit exit = new TargetExit(Direction.valueOf(matcher.group(2).toUpperCase(Locale.ROOT)),
                        Integer.parseInt(matcher.group(3)));
                if (exits.putIfAbsent(id, exit) != null) {
                    throw new MapParserException("A(z) " + id + " célautó kijárata többször szerepel.");
                }
            } catch (IllegalArgumentException e) {
                throw new MapParserException("Hibás célkijárat-megadási sor: " + stripped);
            }
        }
        return exits;
    }

    private static List<String> cleanRows(List<String> rawMap) {
        List<String> rows = new ArrayList<>();
        for (String line : rawMap) {
            String stripped = line.strip();
            if (!stripped.isEmpty() && !stripped.startsWith("#")) {
                rows.add(stripped.replaceAll("\\s+", ""));
            }
        }
        return rows;
    }

    /** A mezők sor-folytonos beolvasási sorrendben érkeznek, így az első a bal felső mező. */
    private static Vehicle toVehicle(char id, List<Position> cells) {
        if (cells.size() < 2 || cells.size() > 3) {
            throw new MapParserException("A(z) " + id + " jármű " + cells.size()
                    + " mezőből áll, de 2 vagy 3 kell.");
        }
        Position first = cells.get(0);
        boolean horizontal = true;
        boolean vertical = true;
        for (int i = 0; i < cells.size(); i++) {
            horizontal &= cells.get(i).equals(new Position(first.getRow(), first.getCol() + i));
            vertical &= cells.get(i).equals(new Position(first.getRow() + i, first.getCol()));
        }
        if (horizontal) {
            return new Vehicle(id, first, cells.size(), Orientation.HORIZONTAL);
        }
        if (vertical) {
            return new Vehicle(id, first, cells.size(), Orientation.VERTICAL);
        }
        throw new MapParserException("A(z) " + id + " jármű mezői nem alkotnak egyenes, összefüggő szakaszt.");
    }
}