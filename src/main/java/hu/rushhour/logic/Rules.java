package hu.rushhour.logic;

import hu.rushhour.model.Board;
import hu.rushhour.model.Direction;
import hu.rushhour.model.Move;
import hu.rushhour.model.Orientation;
import hu.rushhour.model.PlayerType;
import hu.rushhour.model.Position;
import hu.rushhour.model.Vehicle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * A Rush Hour NxM lépésszabályai.
 *
 * <ul>
 *     <li>A soron lévő játékos bármelyik járművet mozgathatja (sajátját, ellenfeléét, semlegeset).</li>
 *     <li>Egy jármű csak a rögzített tengelye mentén mozoghat, egy lépésben tetszőleges számú
 *         egybefüggő üres mezőt ("hosszú lépés").</li>
 *     <li>A járművek nem ugorhatnak át egymáson, nem fedhetik át egymást és nem hagyhatják el a táblát;
 *         kivétel: a lépő játékos a <em>saját</em> céljárművét a <em>saját</em> kijáratán át kicsúsztathatja,
 *         ha az út a tábla széléig szabad. Ez a győzelem.</li>
 * </ul>
 */
public final class Rules {

    /**
     * Hány üres mező van a jármű előtt a megadott irányban (az első akadályig vagy a tábla széléig).
     *
     * @param board tábla
     * @param vehicle jármű
     * @param direction irány (a jármű tengelyével egyező)
     * @return szabad mezők száma
     */
    public int freeSteps(Board board, Vehicle vehicle, Direction direction) {
        int steps = 0;
        Position next = vehicle.front(direction).offset(direction, 1);
        while (board.isFree(next)) {
            steps++;
            next = next.offset(direction, 1);
        }
        return steps;
    }

    /**
     * A jármű vezető cellája és a tábla széle közötti mezők száma.
     *
     * @param board tábla
     * @param vehicle jármű
     * @param direction irány
     * @return távolság a szélig
     */
    public int distanceToEdge(Board board, Vehicle vehicle, Direction direction) {
        Position front = vehicle.front(direction);
        return switch (direction) {
            case UP -> front.row();
            case DOWN -> board.rows() - 1 - front.row();
            case LEFT -> front.col();
            case RIGHT -> board.cols() - 1 - front.col();
        };
    }

    /**
     * Kivezetheti-e a lépő játékos a járművet a táblán kívülre ebben az irányban.
     *
     * @param board tábla
     * @param vehicle jármű
     * @param direction irány
     * @param mover a lépő játékos
     * @return igaz, ha ez a játékos saját céljárműve, ez a kijárata, és az út a szélig szabad
     */
    public boolean canExit(Board board, Vehicle vehicle, Direction direction, PlayerType mover) {
        return vehicle.id() == mover.heroId()
                && board.exitOf(vehicle.id()).filter(direction::equals).isPresent()
                && freeSteps(board, vehicle, direction) == distanceToEdge(board, vehicle, direction);
    }

    /**
     * Egy lépés ellenőrzése és végrehajtása.
     *
     * @param board tábla
     * @param move lépés
     * @param mover a lépő játékos
     * @return a lépés eredménye
     * @throws InvalidMoveException ha a lépés szabálytalan
     */
    public MoveResult apply(Board board, Move move, PlayerType mover) throws InvalidMoveException {
        Vehicle vehicle = board.vehicle(move.vehicleId())
                .orElseThrow(() -> new InvalidMoveException("Nincs ilyen jármű a táblán: " + move.vehicleId()));
        Direction direction = move.direction();
        if (!vehicle.canMove(direction)) {
            String axis = vehicle.orientation() == Orientation.HORIZONTAL ? "vízszintesen" : "függőlegesen";
            throw new InvalidMoveException("A(z) " + vehicle.id() + " jármű csak " + axis + " mozoghat.");
        }
        int free = freeSteps(board, vehicle, direction);
        if (move.steps() <= free) {
            return new MoveResult(board.withVehicle(vehicle.movedBy(direction, move.steps())), false);
        }
        int toEdge = distanceToEdge(board, vehicle, direction);
        if (free < toEdge) {
            Position blocked = vehicle.front(direction).offset(direction, free + 1);
            char blocker = board.vehicleAt(blocked).map(Vehicle::id).orElse('?');
            throw new InvalidMoveException("Az út nem szabad: a(z) " + blocker + " jármű áll a(z) "
                    + blocked.toNotation() + " mezőn (legfeljebb " + free + " mezőt léphetsz).");
        }
        if (canExit(board, vehicle, direction, mover)) {
            return new MoveResult(board.withoutVehicle(vehicle.id()), true);
        }
        if (board.exitOf(vehicle.id()).filter(direction::equals).isPresent()) {
            throw new InvalidMoveException("Csak a saját céljárművedet vezetheted ki a tábláról.");
        }
        throw new InvalidMoveException("A jármű nem léphet le a pályáról (legfeljebb " + free + " mezőt léphet).");
    }

    /**
     * Igaz, ha a lépés szabályos.
     *
     * @param board tábla
     * @param move lépés
     * @param mover a lépő játékos
     * @return szabályos-e
     */
    public boolean isLegal(Board board, Move move, PlayerType mover) {
        try {
            apply(board, move, mover);
            return true;
        } catch (InvalidMoveException e) {
            return false;
        }
    }

    /**
     * Egy jármű összes szabályos lépése az adott játékos számára.
     *
     * @param board tábla
     * @param vehicleId jármű azonosító
     * @param mover a lépő játékos
     * @return szabályos lépések (üres, ha nincs ilyen jármű vagy nem mozdítható)
     */
    public List<Move> legalMoves(Board board, char vehicleId, PlayerType mover) {
        Optional<Vehicle> found = board.vehicle(vehicleId);
        if (found.isEmpty()) {
            return List.of();
        }
        Vehicle vehicle = found.get();
        List<Move> moves = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (!vehicle.canMove(direction)) {
                continue;
            }
            int free = freeSteps(board, vehicle, direction);
            for (int steps = 1; steps <= free; steps++) {
                moves.add(new Move(vehicle.id(), direction, steps));
            }
            if (canExit(board, vehicle, direction, mover)) {
                moves.add(new Move(vehicle.id(), direction, distanceToEdge(board, vehicle, direction)
                        + vehicle.length()));
            }
        }
        return Collections.unmodifiableList(moves);
    }

    /**
     * Az összes szabályos lépés a táblán az adott játékos számára.
     *
     * @param board tábla
     * @param mover a lépő játékos
     * @return szabályos lépések
     */
    public List<Move> legalMoves(Board board, PlayerType mover) {
        List<Move> all = new ArrayList<>();
        for (Vehicle v : board.vehicles()) {
            all.addAll(legalMoves(board, v.id(), mover));
        }
        return Collections.unmodifiableList(all);
    }
}
