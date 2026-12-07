package persistence;

import businesslogic.BoardService;
import businesslogic.AiOpponent;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import model.Board;
import model.GamePhase;
import model.GameState;
import model.Orientation;
import model.Position;
import model.Vehicle;

/** Stores the current board and move count in a UTF-8 properties file. */
public class FileGameStore implements GameStore {

    private static final String VERSION = "1";
    private final Path file;

    public FileGameStore(Path file) {
        if (file == null || file.getFileName() == null) {
            throw new IllegalArgumentException("A mentés helyének fájlnévvel kell rendelkeznie.");
        }
        this.file = file.toAbsolutePath();
    }

    @Override
    public void save(GameState state) throws IOException {
        if (state == null || state.getPhase() != GamePhase.PLAYING
                || state.getPlayerName() == null || state.getLevelName() == null
                || state.getBoardService() == null) {
            throw new IllegalArgumentException("Csak folyamatban lévő, betöltött játék menthető.");
        }

        Board board = state.getBoardService().getBoard();
        Properties properties = new Properties();
        properties.setProperty("version", VERSION);
        properties.setProperty("playerName", state.getPlayerName());
        properties.setProperty("levelName", state.getLevelName());
        properties.setProperty("moveCount", Integer.toString(state.getBoardService().getMoveCount()));
        saveBoard(properties, board, "");
        properties.setProperty("versus", Boolean.toString(state.getAiOpponent() != null));
        if (state.getAiOpponent() != null) {
            BoardService aiService = state.getAiOpponent().getBoardService();
            saveBoard(properties, aiService.getBoard(), "ai.");
            properties.setProperty("ai.moveCount", Integer.toString(aiService.getMoveCount()));
        }

        Path parent = file.getParent();
        Files.createDirectories(parent);
        Path temporaryFile = Files.createTempFile(parent, "rush-hour-save-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporaryFile, StandardCharsets.UTF_8)) {
                properties.store(writer, "Rush Hour saved game");
            }
            try {
                Files.move(temporaryFile, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    @Override
    public Optional<GameState> load() throws IOException {
        if (!Files.exists(file)) {
            return Optional.empty();
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }

        try {
            if (!VERSION.equals(required(properties, "version"))) {
                throw new IOException("Nem támogatott mentésverzió.");
            }
            String playerName = required(properties, "playerName");
            String levelName = required(properties, "levelName");
            int moveCount = nonNegativeInteger(properties);
            GameState state = new GameState();
            state.setPlayerName(playerName);
            state.setLevelName(levelName);
            state.setBoardService(new BoardService(loadBoard(properties, ""), moveCount));
            String versusValue = properties.getProperty("versus", "false");
            if (!"true".equalsIgnoreCase(versusValue) && !"false".equalsIgnoreCase(versusValue)) {
                throw new IOException("Hibás játékmód a mentésben.");
            }
            if (Boolean.parseBoolean(versusValue)) {
                int aiMoveCount = nonNegativeInteger(properties, "ai.moveCount");
                state.setAiOpponent(new AiOpponent(loadBoard(properties, "ai."), aiMoveCount));
            }
            state.setPhase(GamePhase.PLAYING);
            return Optional.of(state);
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new IOException("A mentett játékfájl hibás: " + e.getMessage(), e);
        }
    }

    private static void saveBoard(Properties properties, Board board, String prefix) {
        properties.setProperty(prefix + "boardSize", Integer.toString(board.getBoardSize()));
        properties.setProperty(prefix + "vehicle.count", Integer.toString(board.getVehicles().size()));
        for (int i = 0; i < board.getVehicles().size(); i++) {
            Vehicle vehicle = board.getVehicles().get(i);
            properties.setProperty(prefix + "vehicle." + i, vehicle.getId() + ","
                    + vehicle.getPosition().getRow() + "," + vehicle.getPosition().getCol() + ","
                    + vehicle.getLength() + "," + vehicle.getOrientation());
        }
    }

    private static Board loadBoard(Properties properties, String prefix) throws IOException {
        int boardSize = positiveInteger(properties, prefix + "boardSize");
        int vehicleCount = positiveInteger(properties, prefix + "vehicle.count");
        List<Vehicle> vehicles = new ArrayList<>();
        for (int i = 0; i < vehicleCount; i++) {
            vehicles.add(parseVehicle(required(properties, prefix + "vehicle." + i)));
        }
        return Board.builder().withBoardSize(boardSize).withVehicles(vehicles).build();
    }

    private static Vehicle parseVehicle(String value) throws IOException {
        String[] parts = value.split(",", -1);
        if (parts.length != 5 || parts[0].length() != 1) {
            throw new IOException("Hibás járműadat a mentésben.");
        }
        try {
            return new Vehicle(parts[0].charAt(0),
                    new Position(Integer.parseInt(parts[1]), Integer.parseInt(parts[2])),
                    Integer.parseInt(parts[3]), Orientation.valueOf(parts[4]));
        } catch (IllegalArgumentException e) {
            throw new IOException("Hibás járműadat a mentésben: " + value, e);
        }
    }

    private static String required(Properties properties, String key) throws IOException {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IOException("Hiányzó adat a mentésben: " + key);
        }
        return value;
    }

    private static int positiveInteger(Properties properties, String key) throws IOException {
        int value = integer(properties, key);
        if (value <= 0) {
            throw new IOException("Érvénytelen adat a mentésben: " + key);
        }
        return value;
    }

    private static int nonNegativeInteger(Properties properties) throws IOException {
        return nonNegativeInteger(properties, "moveCount");
    }

    private static int nonNegativeInteger(Properties properties, String key) throws IOException {
        int value = integer(properties, key);
        if (value < 0) {
            throw new IOException("Érvénytelen adat a mentésben: " + key);
        }
        return value;
    }

    private static int integer(Properties properties, String key) throws IOException {
        try {
            return Integer.parseInt(required(properties, key));
        } catch (NumberFormatException e) {
            throw new IOException("Érvénytelen szám a mentésben: " + key, e);
        }
    }
}
