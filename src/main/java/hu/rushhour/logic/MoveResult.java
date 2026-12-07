package hu.rushhour.logic;

import hu.rushhour.model.Board;
import java.util.Objects;

/**
 * Egy végrehajtott lépés eredménye.
 *
 * @param board a lépés utáni tábla
 * @param heroExited igaz, ha a lépéssel a céljármű elhagyta a táblát (győzelem)
 */
public record MoveResult(Board board, boolean heroExited) {

    /**
     * Kanonikus konstruktor ellenőrzéssel.
     */
    public MoveResult {
        Objects.requireNonNull(board, "board");
    }
}
