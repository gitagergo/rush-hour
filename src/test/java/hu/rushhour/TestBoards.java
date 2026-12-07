package hu.rushhour;

import hu.rushhour.model.Board;
import hu.rushhour.persistence.BoardFormatException;
import hu.rushhour.persistence.TextBoardFile;
import java.util.List;

/**
 * Segédosztály tesztpályák rövid, olvasható megadásához.
 */
public final class TestBoards {

    private TestBoards() {
    }

    /**
     * Tábla a szöveges pályaformátum sorai alapján.
     *
     * @param lines a pályafájl sorai
     * @return a tábla
     */
    public static Board of(String... lines) {
        try {
            return new TextBoardFile().parse(List.of(lines)).board();
        } catch (BoardFormatException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
