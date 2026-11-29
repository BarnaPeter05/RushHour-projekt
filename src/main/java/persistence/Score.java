package persistence;

import java.time.Instant;

/** Egy megoldott pálya eredménye: ki, melyik pályát, hány lépésből és mikor oldotta meg. */
public record Score(String player, String level, int moves, Instant playedAt) {

    public Score {
        if (player == null || player.isBlank()) {
            throw new IllegalArgumentException("A játékos neve nem lehet üres.");
        }
        if (level == null || level.isBlank()) {
            throw new IllegalArgumentException("A pálya neve nem lehet üres.");
        }
        if (moves < 1) {
            throw new IllegalArgumentException("A lépésszám legalább 1 kell legyen: " + moves);
        }
        if (playedAt == null) {
            throw new IllegalArgumentException("Az időpont nem lehet null.");
        }
    }
}
