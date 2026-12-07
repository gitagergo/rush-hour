package hu.rushhour.persistence;

import hu.rushhour.model.PlayerScore;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JDBC alapú (alapértelmezésben beágyazott H2) játékos-tároló.
 *
 * <p>Tábla: {@code players(name VARCHAR(100) PRIMARY KEY, wins INT NOT NULL DEFAULT 0)}.</p>
 */
public final class JdbcPlayerRepository implements PlayerRepository {

    /** A játékos nevének legnagyobb hossza. */
    public static final int MAX_NAME_LENGTH = 100;

    private static final Logger LOG = LoggerFactory.getLogger(JdbcPlayerRepository.class);

    private static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS players ("
            + "name VARCHAR(" + MAX_NAME_LENGTH + ") PRIMARY KEY, "
            + "wins INT NOT NULL DEFAULT 0)";
    private static final String SELECT_WINS = "SELECT wins FROM players WHERE name = ?";
    private static final String INSERT = "INSERT INTO players (name, wins) VALUES (?, 0)";
    private static final String INCREMENT = "UPDATE players SET wins = wins + 1 WHERE name = ?";
    private static final String TOP = "SELECT name, wins FROM players ORDER BY wins DESC, name ASC LIMIT ?";

    private final String jdbcUrl;

    /**
     * Új tároló; létrehozza a táblát, ha még nem létezik.
     *
     * @param jdbcUrl JDBC URL, pl. {@code jdbc:h2:./rushhour-db}
     */
    public JdbcPlayerRepository(String jdbcUrl) {
        this.jdbcUrl = Objects.requireNonNull(jdbcUrl, "jdbcUrl");
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute(CREATE_TABLE);
        } catch (SQLException e) {
            throw new PersistenceException("Nem sikerült inicializálni az adatbázist: " + e.getMessage(), e);
        }
        LOG.info("Adatbázis kész: {}", jdbcUrl);
    }

    @Override
    public void ensurePlayer(String name) {
        String key = normalize(name);
        try (Connection c = connect()) {
            ensurePlayer(c, key);
        } catch (SQLException e) {
            throw new PersistenceException("Nem sikerült menteni a játékost: " + e.getMessage(), e);
        }
    }

    @Override
    public void recordWin(String name) {
        String key = normalize(name);
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try {
                ensurePlayer(c, key);
                try (PreparedStatement ps = c.prepareStatement(INCREMENT)) {
                    ps.setString(1, key);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
            LOG.info("Győzelem rögzítve: {}", key);
        } catch (SQLException e) {
            throw new PersistenceException("Nem sikerült rögzíteni a győzelmet: " + e.getMessage(), e);
        }
    }

    @Override
    public int winsOf(String name) {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(SELECT_WINS)) {
            ps.setString(1, normalize(name));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new PersistenceException("Nem sikerült lekérdezni a győzelmeket: " + e.getMessage(), e);
        }
    }

    @Override
    public List<PlayerScore> topPlayers(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("A limit legalább 1: " + limit);
        }
        List<PlayerScore> result = new ArrayList<>();
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(TOP)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new PlayerScore(rs.getString(1), rs.getInt(2)));
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException("Nem sikerült lekérdezni a ranglistát: " + e.getMessage(), e);
        }
        return List.copyOf(result);
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, "sa", "");
    }

    private static void ensurePlayer(Connection c, String key) throws SQLException {
        try (PreparedStatement select = c.prepareStatement(SELECT_WINS)) {
            select.setString(1, key);
            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        try (PreparedStatement insert = c.prepareStatement(INSERT)) {
            insert.setString(1, key);
            insert.executeUpdate();
        }
    }

    private static String normalize(String name) {
        Objects.requireNonNull(name, "name");
        String trimmed = name.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("A játékos neve nem lehet üres.");
        }
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("A játékos neve legfeljebb " + MAX_NAME_LENGTH + " karakter.");
        }
        return trimmed;
    }
}
