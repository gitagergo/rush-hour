package hu.rushhour.persistence.dto;

import java.util.List;
import java.util.Map;

/**
 * Egy folyamatban lévő játék JSON-ba menthető adatátviteli objektuma.
 *
 * @param formatVersion a mentés formátumának verziója
 * @param humanName a humán játékos neve
 * @param currentPlayer soron következő játékos ({@code HUMAN} vagy {@code AI})
 * @param moveCount eddigi lépések száma
 * @param rows sorok száma
 * @param cols oszlopok száma
 * @param exits céljármű → kijárat oldala (pl. {@code "A": "RIGHT"})
 * @param grid a tábla rácssorai ({@code .} üres, betű jármű)
 */
public record SavedGame(
        int formatVersion,
        String humanName,
        String currentPlayer,
        int moveCount,
        int rows,
        int cols,
        Map<String, String> exits,
        List<String> grid) {

    /** Az aktuális formátumverzió. */
    public static final int CURRENT_VERSION = 1;
}
