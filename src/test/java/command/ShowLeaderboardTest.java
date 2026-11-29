package command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import businesslogic.LeaderboardService;
import event.GameEventType;
import java.time.Instant;
import model.GamePhase;
import org.junit.jupiter.api.Test;
import persistence.Score;
import testsupport.CommandTestBase;
import testsupport.InMemoryScoreRepository;

class ShowLeaderboardTest extends CommandTestBase {

    private final InMemoryScoreRepository repository = new InMemoryScoreRepository();
    private final ShowLeaderboard command =
            new ShowLeaderboard(new LeaderboardService(repository, 10), levelService, publisher);

    private void add(String player, String level, int moves, long seconds) {
        repository.save(new Score(player, level, moves, Instant.ofEpochSecond(seconds)));
    }

    @Test
    void showsTheRankingOfTheGivenLevel() {
        add("Anna", "sample", 5, 1);
        add("Bela", "sample", 3, 2);

        run(command, "leaderboard sample");

        assertTrue(anyMessageContains(GameEventType.INFO, "Ranglista - sample"));
        assertTrue(anyMessageContains(GameEventType.INFO, " 1. Bela - 3 lépés"));
        assertTrue(anyMessageContains(GameEventType.INFO, " 2. Anna - 5 lépés"));
    }

    @Test
    void emptyLevelShowsAMessage() {
        run(command, "leaderboard SAMPLE");

        assertTrue(anyMessageContains(GameEventType.INFO, "Még nincs eredmény"));
    }

    @Test
    void withoutArgumentItUsesTheCurrentLevel() {
        state.setLevelName("sample");

        run(command, "leaderboard");

        assertTrue(anyMessageContains(GameEventType.INFO, "Ranglista - sample"));
        assertFalse(anyMessageContains(GameEventType.INFO, "wrongrow"));
    }

    @Test
    void withoutArgumentAndLevelItShowsEveryLevel() {
        run(command, "leaderboard");

        assertTrue(anyMessageContains(GameEventType.INFO, "Ranglista - sample"));
        assertTrue(anyMessageContains(GameEventType.INFO, "Ranglista - wrongrow"));
        assertTrue(anyMessageContains(GameEventType.INFO, "Ranglista - solved"));
    }

    @Test
    void unknownLevelIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> run(command, "leaderboard nincsilyen"));
        assertEquals(0, count(GameEventType.INFO));
    }

    @Test
    void isAvailableInEveryPhase() {
        for (GamePhase phase : GamePhase.values()) {
            assertTrue(command.isApplicableInPhase(phase), phase.name());
        }
        assertEquals("leaderboard [pálya]", command.getSyntax());
        assertFalse(command.match("leaderboard a b").matches());
    }
}
