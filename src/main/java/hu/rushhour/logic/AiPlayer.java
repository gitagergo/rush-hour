package hu.rushhour.logic;

import hu.rushhour.model.Board;
import hu.rushhour.model.Move;
import java.util.Optional;

/**
 * Gépi játékos stratégia.
 */
@FunctionalInterface
public interface AiPlayer {

    /**
     * A következő lépés kiválasztása.
     *
     * @param board az aktuális tábla
     * @return a választott lépés, vagy üres, ha egyáltalán nincs szabályos lépés
     */
    Optional<Move> chooseMove(Board board);
}
