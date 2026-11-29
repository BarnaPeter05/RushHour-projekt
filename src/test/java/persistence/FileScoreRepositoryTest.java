package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileScoreRepositoryTest {

    @TempDir
    Path directory;

    private static Score score(String player, String level, int moves, long seconds) {
        return new Score(player, level, moves, Instant.ofEpochSecond(seconds));
    }

    @Test
    void savedScoresCanBeReadBack() {
        FileScoreRepository repository = new FileScoreRepository(directory.resolve("scores.txt"));

        repository.save(score("Anna", "easy", 6, 100));
        repository.save(score("Bela", "easy", 8, 200));

        assertEquals(List.of(score("Anna", "easy", 6, 100), score("Bela", "easy", 8, 200)),
                repository.findByLevel("easy"));
    }

    @Test
    void scoresAreFilteredByLevelIgnoringCase() {
        FileScoreRepository repository = new FileScoreRepository(directory.resolve("scores.txt"));
        repository.save(score("Anna", "easy", 6, 100));
        repository.save(score("Anna", "hard", 20, 200));

        assertEquals(1, repository.findByLevel("EASY").size());
        assertEquals(1, repository.findByLevel("hard").size());
        assertTrue(repository.findByLevel("medium").isEmpty());
    }

    @Test
    void missingFileMeansNoScores() {
        FileScoreRepository repository = new FileScoreRepository(directory.resolve("nincs.txt"));

        assertTrue(repository.findByLevel("easy").isEmpty());
    }

    @Test
    void parentDirectoriesAreCreated() {
        Path file = directory.resolve("almappa").resolve("scores.txt");
        FileScoreRepository repository = new FileScoreRepository(file);

        repository.save(score("Anna", "easy", 6, 100));

        assertTrue(Files.exists(file));
    }

    @Test
    void separatorCharactersInNamesAreReplaced() {
        FileScoreRepository repository = new FileScoreRepository(directory.resolve("scores.txt"));

        repository.save(score("An\tna", "easy", 6, 100));

        assertEquals("An na", repository.findByLevel("easy").get(0).player());
    }

    @Test
    void malformedLinesAreSkipped() throws IOException {
        Path file = directory.resolve("scores.txt");
        Files.writeString(file, "ez nem eredmény\nAnna\teasy\tx\t1\nAnna\teasy\t0\t1\n\nBela\teasy\t4\t200\n");
        FileScoreRepository repository = new FileScoreRepository(file);

        assertEquals(List.of(score("Bela", "easy", 4, 200)), repository.findByLevel("easy"));
    }

    @Test
    void ioFailuresAreWrapped() {
        FileScoreRepository repository = new FileScoreRepository(directory);

        assertThrows(ScoreStorageException.class, () -> repository.save(score("Anna", "easy", 6, 100)));
        assertThrows(ScoreStorageException.class, () -> repository.findByLevel("easy"));
    }
}