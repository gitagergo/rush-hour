package hu.rushhour.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hu.rushhour.model.PlayerScore;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcPlayerRepositoryTest {

    private JdbcPlayerRepository repository;

    @BeforeEach
    void setUp() {
        // Minden teszt saját, memóriában élő H2 adatbázist kap.
        repository = new JdbcPlayerRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    @Test
    void newPlayerHasZeroWins() {
        repository.ensurePlayer("Anna");
        repository.ensurePlayer("Anna");

        assertEquals(0, repository.winsOf("Anna"));
        assertEquals(List.of(new PlayerScore("Anna", 0)), repository.topPlayers(10));
    }

    @Test
    void recordWinIncrementsAndCreatesPlayer() {
        repository.recordWin("Bob");
        repository.recordWin(" Bob ");
        repository.recordWin("Anna");

        assertEquals(2, repository.winsOf("Bob"));
        assertEquals(1, repository.winsOf("Anna"));
        assertEquals(0, repository.winsOf("Nobody"));
    }

    @Test
    void topPlayersAreOrderedByWinsThenName() {
        repository.recordWin("Cecil");
        repository.recordWin("Bob");
        repository.recordWin("Bob");
        repository.recordWin("Anna");
        repository.ensurePlayer("Dani");

        assertEquals(List.of(
                new PlayerScore("Bob", 2),
                new PlayerScore("Anna", 1),
                new PlayerScore("Cecil", 1)), repository.topPlayers(3));
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> repository.ensurePlayer("  "));
        assertThrows(IllegalArgumentException.class, () -> repository.recordWin("x".repeat(101)));
        assertThrows(NullPointerException.class, () -> repository.winsOf(null));
        assertThrows(IllegalArgumentException.class, () -> repository.topPlayers(0));
    }

    @Test
    void invalidUrlIsReportedAsPersistenceException() {
        PersistenceException e = assertThrows(PersistenceException.class,
                () -> new JdbcPlayerRepository("jdbc:nosuchdriver:x"));
        assertTrue(e.getMessage().contains("adatbázis"));
    }
}
