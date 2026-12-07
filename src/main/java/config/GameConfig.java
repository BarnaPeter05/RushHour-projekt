package config;

/** A játék beállításai. Singleton, a Sudoku GameConfig mintájára. */
public final class GameConfig {

    private static class Holder {
        private static final GameConfig INSTANCE = new GameConfig();
    }

    private final int boardSize = 6;
    private final int exitRow = 2;
    private final char redCarId = 'X';
    private final int leaderboardSize = 10;
    private final String scoreFile = "rush-hour-scores.txt";
    private final String gameSaveFile = "rush-hour-save.properties";

    private GameConfig() {
    }

    public static GameConfig getInstance() {
        return Holder.INSTANCE;
    }

    /** A pálya oldalhossza (6x6). */
    public int getBoardSize() {
        return boardSize;
    }

    /** A kijárat sora a jobb oldalon (0-tól számolva). */
    public int getExitRow() {
        return exitRow;
    }

    /** A kijutó (piros) autó azonosítója a pályafájlokban. */
    public char getRedCarId() {
        return redCarId;
    }

    /** Az eredményeket tároló fájl neve (a program indítási mappájában jön létre). */
    public String getScoreFile() {
        return scoreFile;
    }

    /** A folyamatban lévő játék állását tároló fájl neve. */
    public String getGameSaveFile() {
        return gameSaveFile;
    }

    /** Hány eredményt mutat a ranglista pályánként. */
    public int getLeaderboardSize() {
        return leaderboardSize;
    }
}
