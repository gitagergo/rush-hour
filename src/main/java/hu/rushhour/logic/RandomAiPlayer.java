package hu.rushhour.logic;

import hu.rushhour.model.Board;
import hu.rushhour.model.Move;
import hu.rushhour.model.PlayerType;
import hu.rushhour.model.Vehicle;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A félévi "rém egyszerű" gépi ellenfél: véletlenszerűen választ egy figurát (járművet),
 * majd annak egy véletlen szabályos lépését. Ha a választott figurának nincs szabályos lépése,
 * új figurát választ, egészen addig, amíg mozdítható figurát nem talál.
 */
public final class RandomAiPlayer implements AiPlayer {

    private static final Logger LOG = LoggerFactory.getLogger(RandomAiPlayer.class);

    private final Rules rules;
    private final RandomGenerator random;

    /**
     * Új véletlen gépi játékos.
     *
     * @param rules szabályok
     * @param random véletlenszám-generátor (tesztekben rögzített seed adható meg)
     */
    public RandomAiPlayer(Rules rules, RandomGenerator random) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public Optional<Move> chooseMove(Board board) {
        List<Vehicle> vehicles = List.copyOf(board.vehicles());
        // Végtelen ciklus elkerülése: ha egyik figurának sincs lépése, nincs mit választani.
        if (vehicles.isEmpty() || rules.legalMoves(board, PlayerType.AI).isEmpty()) {
            LOG.warn("A gépi játékosnak nincs szabályos lépése");
            return Optional.empty();
        }
        while (true) {
            Vehicle chosen = vehicles.get(random.nextInt(vehicles.size()));
            List<Move> moves = rules.legalMoves(board, chosen.id(), PlayerType.AI);
            if (!moves.isEmpty()) {
                Move move = moves.get(random.nextInt(moves.size()));
                LOG.debug("AI lépés: {}", move);
                return Optional.of(move);
            }
            LOG.trace("A(z) {} jármű nem mozdítható, új választás", chosen.id());
        }
    }
}
