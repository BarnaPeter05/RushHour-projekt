package command;

import businesslogic.LeaderboardService;
import event.GameEvent;
import event.GameEventPublisher;
import event.GameEventType;

/** Megoldott játék után rögzíti az eredményt, és kiírja a helyezést. */
public class ResultRecorder implements GameEndListener {

    private final LeaderboardService leaderboard;
    private final GameEventPublisher publisher;

    public ResultRecorder(LeaderboardService leaderboard, GameEventPublisher publisher) {
        this.leaderboard = leaderboard;
        this.publisher = publisher;
    }

    @Override
    public void onGameSolved(String player, String level, int moves) {
        int rank = leaderboard.recordResult(player, level, moves);
        publisher.publish(new GameEvent(GameEventType.INFO, "Eredményed rögzítve. Helyezésed a(z) " + level
                + " pályán (a legjobb eredményed alapján): " + rank + "."));
    }
}
