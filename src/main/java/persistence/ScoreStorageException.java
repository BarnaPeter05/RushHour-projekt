package persistence;

/** Az eredmények tárolása vagy olvasása nem sikerült. */
public class ScoreStorageException extends RuntimeException {

    public ScoreStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
