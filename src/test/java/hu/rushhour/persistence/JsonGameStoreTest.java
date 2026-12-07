package hu.rushhour.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hu.rushhour.logic.DefaultBoards;
import hu.rushhour.model.GameState;
import hu.rushhour.model.PlayerType;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonGameStoreTest {

    private final JsonGameStore store = new JsonGameStore(new TextBoardFile());

    @TempDir
    Path tempDir;

    @Test
    void saveAndLoadRoundTrip() throws IOException {
        GameState state = new GameState(DefaultBoards.standard(), PlayerType.AI, "Anna", 7, null);
        Path file = tempDir.resolve("saves/game.json");

        store.save(file, state);
        GameState loaded = store.load(file);

        assertEquals(state, loaded);
        String json = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(json.contains("\"humanName\" : \"Anna\""), json);
        assertTrue(json.contains("AA.G.F..H..."), json);
    }

    @Test
    void finishedGameCannotBeSaved() {
        GameState over = new GameState(DefaultBoards.standard(), PlayerType.AI, "Anna", 7, PlayerType.HUMAN);

        assertThrows(IOException.class, () -> store.save(tempDir.resolve("x.json"), over));
    }

    @Test
    void rejectsBrokenFiles() throws IOException {
        assertLoadFails("{ not json", "Hibás JSON");
        assertLoadFails(json(2, "\"Anna\"", "\"HUMAN\"", 0), "verzió");
        assertLoadFails(json(1, "\" \"", "\"HUMAN\"", 0), "neve");
        assertLoadFails(json(1, "null", "\"HUMAN\"", 0), "neve");
        assertLoadFails(json(1, "\"Anna\"", "null", 0), "Hiányos");
        assertLoadFails(json(1, "\"Anna\"", "\"HUMAN\"", -1), "negatív");
        assertLoadFails(json(1, "\"Anna\"", "\"NOBODY\"", 0), "Ismeretlen játékos");
        assertThrows(IOException.class, () -> store.load(tempDir.resolve("missing.json")));
    }

    private static String json(int version, String name, String player, int moves) {
        return "{\"formatVersion\":" + version + ",\"humanName\":" + name + ",\"currentPlayer\":" + player
                + ",\"moveCount\":" + moves + ",\"rows\":1,\"cols\":4,"
                + "\"exits\":{\"A\":\"RIGHT\",\"B\":\"LEFT\"},\"grid\":[\"AABB\"]}";
    }

    private void assertLoadFails(String content, String fragment) throws IOException {
        Path file = tempDir.resolve("broken.json");
        Files.writeString(file, content, StandardCharsets.UTF_8);
        IOException e = assertThrows(IOException.class, () -> store.load(file));
        assertTrue(e.getMessage().contains(fragment), fragment + " vs " + e.getMessage());
    }
}
