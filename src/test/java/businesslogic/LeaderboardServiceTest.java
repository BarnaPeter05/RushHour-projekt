package businesslogic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import persistence.Score;
import testsupport.InMemoryScoreRepository;

class LeaderboardServiceTest {

    private final InMemoryScoreRepository repository = new InMemoryScoreRepository();
    private final LeaderboardService service = new LeaderboardService(repository, 3,
            Clock.fixed(Instant.ofEpochSecond(1000), ZoneOffset.UTC));

    private void add(String player, String level, int moves, long seconds) {
        repository.save(new Score(player, level, moves, Instant.ofEpochSecond(seconds)));
    }

    private static List<String> names(List<Score> scores) {
        List<String> result = new ArrayList<>();
        for (Score score : scores) {
            result.add(score.player() + ":" + score.moves());
        }
        return result;
    }

    @Test
    void rankingIsSortedByMovesThenByTime() {
        add("Anna", "easy", 5, 100);
        add("Bela", "easy", 3, 300);
        add("Cili", "easy", 5, 50);

        assertEquals(List.of("Bela:3", "Cili:5", "Anna:5"), names(service.getRanking("easy")));
    }

    @Test
    void onlyTheBestResultOfEachPlayerCounts() {
        add("Anna", "easy", 7, 1);
        add("Anna", "easy", 4, 2);
        add("Anna", "easy", 9, 3);
        add("anna", "easy", 6, 4);
        add("Bela", "easy", 5, 5);

        assertEquals(List.of("Anna:4", "Bela:5"), names(service.getRanking("easy")));
    }

    @Test
    void equalMovesAndTimeAreOrderedByName() {
        add("Cili", "easy", 5, 100);
        add("Anna", "easy", 5, 100);
        add("bela", "easy", 5, 100);

        assertEquals(List.of("Anna:5", "bela:5", "Cili:5"), names(service.getRanking("easy")));
    }

    @Test
    void topIsLimitedToTheConfiguredSize() {
        add("Anna", "easy", 1, 1);
        add("Bela", "easy", 2, 2);
        add("Cili", "easy", 3, 3);
        add("Dani", "easy", 4, 4);

        assertEquals(List.of("Anna:1", "Bela:2", "Cili:3"), names(service.getTop("easy")));
        assertEquals(4, service.getRanking("easy").size());
    }

    @Test
    void otherLevelsDoNotMix() {
        add("Anna", "easy", 5, 1);
        add("Bela", "hard", 15, 2);

        assertEquals(List.of("Anna:5"), names(service.getRanking("easy")));
        assertTrue(service.getTop("medium").isEmpty());
    }

    @Test
    void recordResultSavesAndReturnsTheRank() {
        assertEquals(1, service.recordResult("Bela", "easy", 3));
        assertEquals(2, service.recordResult("Anna", "easy", 5));
        assertEquals(2, service.recordResult("Anna", "easy", 9));
        assertEquals(2, service.recordResult("Cili", "easy", 3));
        assertEquals(4, repository.all().size());
        assertEquals(Instant.ofEpochSecond(1000), repository.all().get(0).playedAt());
    }

    @Test
    void invalidSizeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LeaderboardService(repository, 0));
    }

    @Test
    void defaultClockServiceWorks() {
        LeaderboardService real = new LeaderboardService(repository, 5);

        assertEquals(1, real.recordResult("Anna", "easy", 4));
    }
}
