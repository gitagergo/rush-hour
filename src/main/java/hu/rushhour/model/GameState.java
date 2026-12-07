package hu.rushhour.model;

import java.util.Objects;
import java.util.Optional;

/**
 * A játék teljes, megváltoztathatatlan állapota.
 *
 * @param board a tábla
 * @param currentPlayer a soron következő játékos
 * @param humanName a humán játékos neve
 * @param moveCount az eddig megtett lépések száma
 * @param winner a győztes, vagy {@code null}, ha a játék még tart
 */
public record GameState(Board board, PlayerType currentPlayer, String humanName, int moveCount, PlayerType winner) {

    /**
     * Kanonikus konstruktor ellenőrzésekkel.
     */
    public GameState {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(currentPlayer, "currentPlayer");
        Objects.requireNonNull(humanName, "humanName");
        if (moveCount < 0) {
            throw new IllegalArgumentException("A lépésszám nem lehet negatív");
        }
    }

    /**
     * Új játék kezdőállapota: a humán játékos kezd.
     *
     * @param board kezdő tábla
     * @param humanName játékos neve
     * @return kezdőállapot
     */
    public static GameState newGame(Board board, String humanName) {
        return new GameState(board, PlayerType.HUMAN, humanName, 0, null);
    }

    public boolean isOver() {
        return winner != null;
    }

    public Optional<PlayerType> winnerIfAny() {
        return Optional.ofNullable(winner);
    }

    /**
     * Állapot passz után (nincs szabályos lépés): a kör átkerül az ellenfélhez.
     *
     * @return új állapot
     */
    public GameState passTurn() {
        return new GameState(board, currentPlayer.opponent(), humanName, moveCount, winner);
    }

    /**
     * Állapot egy lépés után: új tábla, a lépésszám nő, a kör átkerül az ellenfélhez.
     *
     * @param newBoard új tábla
     * @param heroExited kivezette-e a lépő játékos a céljárművét
     * @return új állapot
     */
    public GameState afterMove(Board newBoard, boolean heroExited) {
        PlayerType newWinner = heroExited ? currentPlayer : null;
        return new GameState(newBoard, currentPlayer.opponent(), humanName, moveCount + 1, newWinner);
    }
}
