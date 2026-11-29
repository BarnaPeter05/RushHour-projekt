package testsupport;

import java.util.ArrayList;
import java.util.List;
import persistence.Score;
import persistence.ScoreRepository;

/** Memóriában tartott eredménytároló a tesztekhez. */
public class InMemoryScoreRepository implements ScoreRepository {

    private final List<Score> scores = new ArrayList<>();

    @Override
    public void save(Score score) {
        scores.add(score);
    }

    @Override
    public List<Score> findByLevel(String level) {
        List<Score> result = new ArrayList<>();
        for (Score score : scores) {
            if (score.level().equalsIgnoreCase(level)) {
                result.add(score);
            }
        }
        return result;
    }

    public List<Score> all() {
        return List.copyOf(scores);
    }
}
