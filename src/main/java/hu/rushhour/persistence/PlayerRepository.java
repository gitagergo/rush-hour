package hu.rushhour.persistence;

import hu.rushhour.model.PlayerScore;
import java.util.List;

/**
 * Játékosok és győzelmeik tárolása.
 */
public interface PlayerRepository {

    /**
     * Felveszi a játékost (0 győzelemmel), ha még nem létezik.
     *
     * @param name játékos neve
     */
    void ensurePlayer(String name);

    /**
     * Egy győzelem jóváírása (szükség esetén a játékos létrehozásával).
     *
     * @param name játékos neve
     */
    void recordWin(String name);

    /**
     * A játékos győzelmeinek száma (0, ha nem létezik).
     *
     * @param name játékos neve
     * @return győzelmek száma
     */
    int winsOf(String name);

    /**
     * Ranglista: győzelmek szerint csökkenő, azonos győzelemszámnál név szerint rendezve.
     *
     * @param limit legfeljebb ennyi sor
     * @return a ranglista
     */
    List<PlayerScore> topPlayers(int limit);
}
