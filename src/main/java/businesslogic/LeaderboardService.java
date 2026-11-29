package businesslogic;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import persistence.Score;
import persistence.ScoreRepository;

/**
 * A ranglista szabályai: pályánként, játékosonként a legjobb (legkevesebb lépéses) eredmény számít.
 * Azonos lépésszámnál az előbb elért eredmény, azonos időnél a név szerinti sorrend dönt.
 */
public class LeaderboardService {

    private static final Comparator<Score> ORDER = Comparator
            .comparingInt(Score::moves)
            .thenComparing(Score::playedAt)
            .thenComparing(score -> score.player().toLowerCase(Locale.ROOT));

    private final ScoreRepository repository;
    private final int size;
    private final Clock clock;

    public LeaderboardService(ScoreRepository repository, int size) {
        this(repository, size, Clock.systemUTC());
    }

    /** Az óra kívülről adható, így az időrendi viselkedés tesztelhető. */
    public LeaderboardService(ScoreRepository repository, int size, Clock clock) {
        if (size < 1) {
            throw new IllegalArgumentException("A ranglista mérete legalább 1 kell legyen: " + size);
        }
        this.repository = repository;
        this.size = size;
        this.clock = clock;
    }

    /**
     * Elmenti az eredményt.
     *
     * @return a játékos helyezése a pályán (1-től), a legjobb eredménye alapján
     */
    public int recordResult(String player, String level, int moves) {
        repository.save(new Score(player, level, moves, clock.instant()));
        List<Score> ranking = getRanking(level);
        for (int i = 0; i < ranking.size(); i++) {
            if (ranking.get(i).player().equalsIgnoreCase(player)) {
                return i + 1;
            }
        }
        throw new IllegalStateException("Az elmentett eredmény nem található a ranglistán.");
    }

    /** A pálya teljes ranglistája: játékosonként a legjobb eredmény, helyezés szerint rendezve. */
    public List<Score> getRanking(String level) {
        Map<String, Score> bestByPlayer = new HashMap<>();
        for (Score score : repository.findByLevel(level)) {
            bestByPlayer.merge(score.player().toLowerCase(Locale.ROOT), score,
                    (current, candidate) -> ORDER.compare(candidate, current) < 0 ? candidate : current);
        }
        List<Score> ranking = new ArrayList<>(bestByPlayer.values());
        ranking.sort(ORDER);
        return ranking;
    }

    /** A pálya ranglistájának első néhány helye (a beállított méretig). */
    public List<Score> getTop(String level) {
        List<Score> ranking = getRanking(level);
        return ranking.subList(0, Math.min(size, ranking.size()));
    }
}
