package hu.rushhour.model;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Egy mező helye a táblán (0-tól indexelt sor és oszlop).
 *
 * <p>A felhasználó felé a megszokott jelölést használjuk: az oszlopokat
 * betűk ({@code a, b, c, ...}), a sorokat számok ({@code 1, 2, 3, ...}) jelölik,
 * pl. {@code c3}. A játék belső logikája ettől az ábrázolástól nem függ.</p>
 *
 * @param row a sor indexe (0-tól)
 * @param col az oszlop indexe (0-tól)
 */
public record Position(int row, int col) {

    private static final Pattern NOTATION = Pattern.compile("([a-z])(\\d+)");
    private static final int LETTERS = 26;

    /**
     * Az adott irányban {@code steps} lépéssel eltolt pozíció.
     *
     * @param direction irány
     * @param steps lépések száma
     * @return új pozíció
     */
    public Position offset(Direction direction, int steps) {
        return new Position(row + direction.rowDelta() * steps, col + direction.colDelta() * steps);
    }

    /**
     * Pozíció szöveges jelölése, pl. {@code a1}.
     *
     * @return a jelölés
     */
    public String toNotation() {
        if (col < 0 || col >= LETTERS) {
            return "(" + row + "," + col + ")";
        }
        return String.valueOf((char) ('a' + col)) + (row + 1);
    }

    /**
     * Jelölés (pl. {@code c3}) értelmezése.
     *
     * @param notation a jelölés
     * @return pozíció, ha a jelölés érvényes
     */
    public static Optional<Position> fromNotation(String notation) {
        if (notation == null) {
            return Optional.empty();
        }
        Matcher m = NOTATION.matcher(notation.trim().toLowerCase(Locale.ROOT));
        if (!m.matches()) {
            return Optional.empty();
        }
        int col = m.group(1).charAt(0) - 'a';
        int row = Integer.parseInt(m.group(2)) - 1;
        if (row < 0) {
            return Optional.empty();
        }
        return Optional.of(new Position(row, col));
    }

    @Override
    public String toString() {
        return toNotation();
    }
}
