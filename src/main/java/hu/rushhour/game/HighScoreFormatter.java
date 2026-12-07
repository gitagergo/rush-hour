package hu.rushhour.game;

import hu.rushhour.model.PlayerScore;
import java.util.List;

/**
 * A high score tábla szöveges formázása.
 */
public final class HighScoreFormatter {

    private HighScoreFormatter() {
    }

    /**
     * Ranglista táblázatként.
     *
     * @param scores rendezett ranglista
     * @return többsoros szöveg
     */
    public static String format(List<PlayerScore> scores) {
        String nl = System.lineSeparator();
        if (scores.isEmpty()) {
            return "=== High score ===" + nl + "(még nincs eredmény)";
        }
        int width = Math.max("Játékos".length(),
                scores.stream().mapToInt(s -> s.name().length()).max().orElse(0));
        StringBuilder sb = new StringBuilder("=== High score ===").append(nl);
        sb.append(String.format("%3s  %-" + width + "s  %s", "#", "Játékos", "Győzelem")).append(nl);
        int rank = 1;
        for (PlayerScore s : scores) {
            sb.append(String.format("%3d. %-" + width + "s  %d", rank++, s.name(), s.wins())).append(nl);
        }
        return sb.toString().stripTrailing();
    }
}
