package hu.rushhour.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hu.rushhour.model.PlayerScore;
import java.util.List;
import org.junit.jupiter.api.Test;

class HighScoreFormatterTest {

    @Test
    void emptyTable() {
        assertTrue(HighScoreFormatter.format(List.of()).contains("még nincs eredmény"));
    }

    @Test
    void formatsRankedRows() {
        String[] lines = HighScoreFormatter.format(List.of(
                new PlayerScore("Kovács Bélané", 5),
                new PlayerScore("Bob", 2))).split("\\R");

        assertEquals("=== High score ===", lines[0]);
        assertEquals("  #  Játékos        Győzelem", lines[1]);
        assertEquals("  1. Kovács Bélané  5", lines[2]);
        assertEquals("  2. Bob            2", lines[3]);
    }
}
