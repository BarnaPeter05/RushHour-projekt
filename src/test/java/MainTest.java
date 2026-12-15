import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import businesslogic.LevelService;
import command.LevelStarter;
import event.GameEventPublisher;
import model.GamePhase;
import model.GameState;
import org.junit.jupiter.api.Test;

class MainTest {

    @Test
    void startupLoadsTheDefaultLevel() {
        GameState state = new GameState();
        LevelStarter starter = new LevelStarter(LevelService.createDefault(), new GameEventPublisher());

        Main.startDefaultGame(state, starter);

        assertEquals(GamePhase.PLAYING, state.getPhase());
        assertEquals("Játékos", state.getPlayerName());
        assertEquals("beginner", state.getLevelName());
        assertFalse(state.getBoardService().getBoard().getVehicles().isEmpty());
    }
}
