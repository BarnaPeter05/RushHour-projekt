package persistence;

import java.util.List;

/** Az eredmények tárolója. A megvalósítás cserélhető (fájl, adatbázis), a játék csak ezt ismeri. */
public interface ScoreRepository {

    /** @throws ScoreStorageException ha a mentés nem sikerült */
    void save(Score score);

    /** Egy pálya összes tárolt eredménye (a pálya nevére nem érzékeny a kis- és nagybetű). */
    List<Score> findByLevel(String level);
}
