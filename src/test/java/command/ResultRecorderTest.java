package command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import businesslogic.LeaderboardService;
import event.GameEventType;
import org.junit.jupiter.api.Test;
import testsupport.CommandTestBase;
import testsupport.InMemoryScoreRepository;

class ResultRecorderTest extends CommandTestBase {

    private final InMemoryScoreRepository repository = new InMemoryScoreRepository();
    private final ResultRecorder recorder = new ResultRecorder(new LeaderboardService(repository, 10), publisher);

    @Test
    void savesTheResultAndReportsTheRank() {
        recorder.onGameSolved("Anna", "sample", 2);

        assertEquals(1, repository.all().size());
        assertEquals("Anna", repository.all().get(0).player());
        assertEquals(2, repository.all().get(0).moves());
        assertTrue(anyMessageContains(GameEventType.INFO, "Helyezésed a(z) sample pályán"));
        assertTrue(anyMessageContains(GameEventType.INFO, ": 1."));
    }

    @Test
    void laterBetterPlayerPushesTheEarlierOneDown() {
        recorder.onGameSolved("Anna", "sample", 5);
        recorder.onGameSolved("Bela", "sample", 3);

        assertTrue(anyMessageContains(GameEventType.INFO, ": 1."));
        assertEquals(2, repository.all().size());
    }
}
