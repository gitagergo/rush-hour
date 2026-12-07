package hu.rushhour.model;

import java.util.Objects;

/**
 * Egy fájlból beolvasott / fájlba írt játékállás: a tábla és a soron következő játékos.
 *
 * @param board tábla
 * @param turn soron következő játékos
 */
public record BoardSnapshot(Board board, PlayerType turn) {

    /**
     * Kanonikus konstruktor ellenőrzésekkel.
     */
    public BoardSnapshot {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(turn, "turn");
    }
}
