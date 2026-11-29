package persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Az eredményeket egy szöveges fájlba írja, soronként: játékos, pálya, lépésszám és időpont
 * (epoch másodperc), tabulátorral elválasztva. A fájl az első mentéskor jön létre.
 */
public class FileScoreRepository implements ScoreRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(FileScoreRepository.class);
    private static final String SEPARATOR = "\t";
    private static final int FIELD_COUNT = 4;

    private final Path file;

    public FileScoreRepository(Path file) {
        this.file = file;
    }

    @Override
    public void save(Score score) {
        String line = clean(score.player()) + SEPARATOR + clean(score.level()) + SEPARATOR + score.moves()
                + SEPARATOR + score.playedAt().getEpochSecond() + System.lineSeparator();
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(file, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            LOGGER.error("Az eredmény mentése nem sikerült.", e);
            throw new ScoreStorageException("Az eredmény mentése nem sikerült: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Score> findByLevel(String level) {
        List<Score> result = new ArrayList<>();
        if (!Files.exists(file)) {
            return result;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                Score score = parse(line);
                if (score != null && score.level().equalsIgnoreCase(level)) {
                    result.add(score);
                }
            }
        } catch (IOException e) {
            LOGGER.error("Az eredmények olvasása nem sikerült.", e);
            throw new ScoreStorageException("Az eredmények olvasása nem sikerült: " + e.getMessage(), e);
        }
        return result;
    }

    /** A hibás sort kihagyja (és naplózza), hogy egy sérült sor ne tegye használhatatlanná a ranglistát. */
    private static Score parse(String line) {
        if (line.isBlank()) {
            return null;
        }
        String[] parts = line.split(SEPARATOR, -1);
        if (parts.length != FIELD_COUNT) {
            LOGGER.warn("Hibás eredménysor kihagyva: {}", line);
            return null;
        }
        try {
            return new Score(parts[0], parts[1], Integer.parseInt(parts[2]),
                    Instant.ofEpochSecond(Long.parseLong(parts[3])));
        } catch (IllegalArgumentException | DateTimeException e) {
            LOGGER.warn("Hibás eredménysor kihagyva: {}", line);
            return null;
        }
    }

    private static String clean(String text) {
        return text.replaceAll("[\\t\\r\\n]", " ");
    }
}
