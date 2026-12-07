package hu.rushhour.model;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Az NxM-es játéktábla megváltoztathatatlan pillanatképe: méret, járművek és kijáratok.
 *
 * <p>Minden módosító művelet új {@code Board} példányt ad vissza.</p>
 */
public final class Board {

    private final int rows;
    private final int cols;
    private final SortedMap<Character, Vehicle> vehicles;
    private final SortedMap<Character, Direction> exits;

    /**
     * Létrehoz egy táblát és ellenőrzi az elrendezés érvényességét.
     *
     * @param rows sorok száma (N)
     * @param cols oszlopok száma (M)
     * @param vehicles a táblán lévő járművek
     * @param exits céljármű-azonosító → kijárat oldala
     * @throws IllegalArgumentException ha az elrendezés érvénytelen
     */
    public Board(int rows, int cols, Collection<Vehicle> vehicles, Map<Character, Direction> exits) {
        if (rows < 1 || cols < 1) {
            throw new IllegalArgumentException("A tábla mérete pozitív kell legyen: " + rows + "x" + cols);
        }
        Objects.requireNonNull(vehicles, "vehicles");
        Objects.requireNonNull(exits, "exits");
        this.rows = rows;
        this.cols = cols;

        SortedMap<Character, Vehicle> byId = new TreeMap<>();
        Map<Position, Character> occupied = new HashMap<>();
        for (Vehicle v : vehicles) {
            if (byId.put(v.id(), v) != null) {
                throw new IllegalArgumentException("Duplikált jármű azonosító: " + v.id());
            }
            for (Position p : v.cells()) {
                if (!isInside(p)) {
                    throw new IllegalArgumentException("A(z) " + v.id() + " jármű lelóg a tábláról: " + p);
                }
                Character other = occupied.put(p, v.id());
                if (other != null) {
                    throw new IllegalArgumentException(
                            "A(z) " + v.id() + " és " + other + " jármű átfedi egymást: " + p);
                }
            }
        }
        SortedMap<Character, Direction> exitMap = new TreeMap<>();
        exits.forEach((id, side) -> {
            Objects.requireNonNull(side, "side");
            char key = Character.toUpperCase(id);
            Vehicle v = byId.get(key);
            if (v != null && !v.canMove(side)) {
                throw new IllegalArgumentException(
                        "A(z) " + key + " jármű tájolása nem engedi a(z) " + side + " kijáratot");
            }
            exitMap.put(key, side);
        });
        this.vehicles = Collections.unmodifiableSortedMap(byId);
        this.exits = Collections.unmodifiableSortedMap(exitMap);
    }

    public int rows() {
        return rows;
    }

    public int cols() {
        return cols;
    }

    /**
     * A táblán lévő járművek azonosító szerint rendezve.
     *
     * @return módosíthatatlan nézet
     */
    public Collection<Vehicle> vehicles() {
        return vehicles.values();
    }

    /**
     * A kijáratok (céljármű-azonosító → oldal).
     *
     * @return módosíthatatlan nézet
     */
    public Map<Character, Direction> exits() {
        return exits;
    }

    /**
     * Jármű keresése azonosító alapján.
     *
     * @param id azonosító
     * @return a jármű, ha a táblán van
     */
    public Optional<Vehicle> vehicle(char id) {
        return Optional.ofNullable(vehicles.get(Character.toUpperCase(id)));
    }

    /**
     * Egy céljármű kijáratának oldala.
     *
     * @param id céljármű azonosító
     * @return a kijárat oldala, ha van
     */
    public Optional<Direction> exitOf(char id) {
        return Optional.ofNullable(exits.get(Character.toUpperCase(id)));
    }

    /**
     * Egy céljármű kijárati koordinátája: a sávjának táblaszéli mezője a kijárat oldalán.
     *
     * @param id céljármű azonosító
     * @return a kijárati mező, ha a jármű a táblán van és van kijárata
     */
    public Optional<Position> exitCell(char id) {
        Optional<Vehicle> v = vehicle(id);
        Optional<Direction> side = exitOf(id);
        if (v.isEmpty() || side.isEmpty()) {
            return Optional.empty();
        }
        Position p = v.get().position();
        return Optional.of(switch (side.get()) {
            case UP -> new Position(0, p.col());
            case DOWN -> new Position(rows - 1, p.col());
            case LEFT -> new Position(p.row(), 0);
            case RIGHT -> new Position(p.row(), cols - 1);
        });
    }

    /**
     * Rajta van-e a mező a táblán.
     *
     * @param p mező
     * @return igaz, ha a táblán belül van
     */
    public boolean isInside(Position p) {
        return p.row() >= 0 && p.row() < rows && p.col() >= 0 && p.col() < cols;
    }

    /**
     * A mezőt elfoglaló jármű.
     *
     * @param p mező
     * @return a jármű, ha van
     */
    public Optional<Vehicle> vehicleAt(Position p) {
        return vehicles.values().stream().filter(v -> v.occupies(p)).findFirst();
    }

    /**
     * Üres-e a (táblán belüli) mező.
     *
     * @param p mező
     * @return igaz, ha a mező a táblán van és szabad
     */
    public boolean isFree(Position p) {
        return isInside(p) && vehicleAt(p).isEmpty();
    }

    /**
     * Új tábla, amelyben a jármű a megadott új állapotára cserélődik.
     *
     * @param updated a jármű új állapota (azonos azonosítóval)
     * @return új tábla
     */
    public Board withVehicle(Vehicle updated) {
        if (!vehicles.containsKey(updated.id())) {
            throw new IllegalArgumentException("Nincs ilyen jármű a táblán: " + updated.id());
        }
        Map<Character, Vehicle> copy = new TreeMap<>(vehicles);
        copy.put(updated.id(), updated);
        return new Board(rows, cols, copy.values(), exits);
    }

    /**
     * Új tábla a megadott jármű nélkül (pl. amikor egy céljármű elhagyta a táblát).
     *
     * @param id jármű azonosító
     * @return új tábla
     */
    public Board withoutVehicle(char id) {
        Map<Character, Vehicle> copy = new TreeMap<>(vehicles);
        if (copy.remove(Character.toUpperCase(id)) == null) {
            throw new IllegalArgumentException("Nincs ilyen jármű a táblán: " + id);
        }
        return new Board(rows, cols, copy.values(), exits);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Board other)) {
            return false;
        }
        return rows == other.rows && cols == other.cols
                && vehicles.equals(other.vehicles) && exits.equals(other.exits);
    }

    @Override
    public int hashCode() {
        return Objects.hash(rows, cols, vehicles, exits);
    }

    @Override
    public String toString() {
        return "Board[" + rows + "x" + cols + ", vehicles=" + vehicles.values() + ", exits=" + exits + "]";
    }
}
