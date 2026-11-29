package persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ScoreTest {

    private static final Instant NOW = Instant.ofEpochSecond(1000);

    @Test
    void storesItsValues() {
        Score score = new Score("Anna", "easy", 6, NOW);

        assertEquals("Anna", score.player());
        assertEquals("easy", score.level());
        assertEquals(6, score.moves());
        assertEquals(NOW, score.playedAt());
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Score(null, "easy", 6, NOW));
        assertThrows(IllegalArgumentException.class, () -> new Score("  ", "easy", 6, NOW));
        assertThrows(IllegalArgumentException.class, () -> new Score("Anna", null, 6, NOW));
        assertThrows(IllegalArgumentException.class, () -> new Score("Anna", "", 6, NOW));
        assertThrows(IllegalArgumentException.class, () -> new Score("Anna", "easy", 0, NOW));
        assertThrows(IllegalArgumentException.class, () -> new Score("Anna", "easy", 6, null));
    }
}
