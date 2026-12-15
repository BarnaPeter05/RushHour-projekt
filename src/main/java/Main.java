import businesslogic.LeaderboardService;
import businesslogic.LevelService;
import command.BackToMenu;
import command.CommandRegistry;
import command.Exit;
import command.GameEngine;
import command.Help;
import command.LevelStarter;
import command.ListLevels;
import command.ListMoves;
import command.LoadLevel;
import command.MoveVehicle;
import command.Restart;
import command.ResumeGame;
import command.SaveGame;
import command.SetName;
import command.ResultRecorder;
import command.ShowBoard;
import command.ShowLeaderboard;
import command.VersusLevel;
import config.GameConfig;
import event.GameEvent;
import event.GameEventPublisher;
import event.GameEventType;
import event.listener.AuditLoggerListener;
import event.listener.ConsoleEventPrinter;
import event.listener.ErrorCounter;
import java.nio.file.Path;
import java.util.Scanner;
import model.GameState;
import persistence.FileScoreRepository;
import persistence.FileGameStore;

public class Main {

    public static void main(String[] args) {
        GameConfig config = GameConfig.getInstance();

        GameEventPublisher publisher = new GameEventPublisher();
        ErrorCounter errorCounter = new ErrorCounter();
        publisher.subscribe(new ConsoleEventPrinter());
        publisher.subscribe(new AuditLoggerListener());
        publisher.subscribe(errorCounter);

        GameState state = new GameState();
        LevelService levelService = LevelService.createDefault();
        LevelStarter starter = new LevelStarter(levelService, publisher);
        startDefaultGame(state, starter);
        LeaderboardService leaderboard = new LeaderboardService(
                new FileScoreRepository(Path.of(config.getScoreFile())), config.getLeaderboardSize());
        FileGameStore gameStore = new FileGameStore(Path.of(config.getGameSaveFile()));

        CommandRegistry registry = new CommandRegistry();
        registry.register(new Help(publisher, registry::getCommands));
        registry.register(new SetName(publisher));
        registry.register(new ListLevels(levelService, publisher));
        registry.register(new LoadLevel(starter));
        registry.register(new VersusLevel(starter, publisher));
        registry.register(new ShowBoard(publisher));
        registry.register(new ListMoves(publisher));
        registry.register(new MoveVehicle(publisher));
        registry.register(new Restart(starter));
        registry.register(new BackToMenu(publisher));
        registry.register(new ShowLeaderboard(leaderboard, levelService, publisher));
        registry.register(new SaveGame(gameStore, publisher));
        registry.register(new ResumeGame(gameStore, publisher));
        registry.register(new Exit());

        String welcome = "Rush Hour - pályaméret: " + config.getBoardSize() + "x" + config.getBoardSize();
        String hint = "Már a beginner pályán vagy. A nevedet a name <játékosnév> paranccsal módosíthatod; "
                + "másik pályához válaszd a menüt (menu), majd a load <pálya> vagy versus parancsot.";
        publisher.publish(new GameEvent(GameEventType.GAME_STARTED, welcome + "\n" + hint));

        new GameEngine(state, registry, publisher, new Scanner(System.in),
                new ResultRecorder(leaderboard, publisher)).run();

        System.out.println("Hibás bemenetek és hibák száma: " + errorCounter.getErrorCount());
    }

    static void startDefaultGame(GameState state, LevelStarter starter) {
        state.setPlayerName("Játékos");
        starter.start(state, "beginner");
    }
}
