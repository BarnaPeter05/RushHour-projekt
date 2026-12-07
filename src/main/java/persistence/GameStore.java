package persistence;

import java.io.IOException;
import java.util.Optional;
import model.GameState;

/** Persistent storage for an unfinished game. */
public interface GameStore {

    void save(GameState state) throws IOException;

    Optional<GameState> load() throws IOException;
}
