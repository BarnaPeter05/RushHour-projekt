package command;

/** Értesítés egy megoldott játékról (pl. az eredmény rögzítéséhez). */
@FunctionalInterface
public interface GameEndListener {

    void onGameSolved(String player, String level, int moves);
}
