package hu.rushhour.persistence;

import hu.rushhour.model.Board;
import hu.rushhour.model.BoardSnapshot;
import hu.rushhour.model.Direction;
import hu.rushhour.model.Orientation;
import hu.rushhour.model.PlayerType;
import hu.rushhour.model.Position;
import hu.rushhour.model.Vehicle;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Pálya / játékállás olvasása és írása egyszerű, ember által is szerkeszthető szövegfájlba.
 *
 * <pre>
 * # megjegyzés
 * size 6 12
 * exit A RIGHT
 * exit B LEFT
 * turn HUMAN
 * ..C...DD..E.
 * ..C..F....E.
 * AA.G.F..H...
 * ...G...JH.BB
 * .KKK...J..L.
 * MM.....NNNL.
 * </pre>
 *
 * <p>A rácssorokban a {@code .} üres mezőt, a betűk járműveket jelölnek (azonos betű = azonos jármű).
 * Az {@code A} a humán, a {@code B} a gépi játékos céljárműve; mindkettőhöz kötelező kijáratot megadni.
 * A {@code turn} sor elhagyható (alapértelmezés: {@code HUMAN}). A rácssorokban a szóközök
 * figyelmen kívül maradnak.</p>
 */
public final class TextBoardFile {

    private static final char EMPTY = '.';

    /**
     * Játékállás beolvasása fájlból.
     *
     * @param file fájl
     * @return a beolvasott állás
     * @throws IOException olvasási vagy formátum hiba esetén
     */
    public BoardSnapshot read(Path file) throws IOException {
        return parse(Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    /**
     * Játékállás kiírása fájlba.
     *
     * @param file fájl
     * @param snapshot az állás
     * @throws IOException írási hiba esetén
     */
    public void write(Path file, BoardSnapshot snapshot) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, format(snapshot), StandardCharsets.UTF_8);
    }

    /**
     * Állás szöveges sorokká alakítása.
     *
     * @param snapshot állás
     * @return a fájl sorai
     */
    public List<String> format(BoardSnapshot snapshot) {
        Board board = snapshot.board();
        List<String> lines = new ArrayList<>();
        lines.add("# Rush Hour NxM palya");
        lines.add("size " + board.rows() + " " + board.cols());
        board.exits().forEach((id, side) -> lines.add("exit " + id + " " + side.name()));
        lines.add("turn " + snapshot.turn().name());
        lines.addAll(gridLines(board));
        return lines;
    }

    /**
     * A tábla rácssorai ({@code .} üres mező, betű jármű).
     *
     * @param board tábla
     * @return rácssorok
     */
    public List<String> gridLines(Board board) {
        char[][] grid = new char[board.rows()][board.cols()];
        for (char[] row : grid) {
            Arrays.fill(row, EMPTY);
        }
        for (Vehicle v : board.vehicles()) {
            for (Position p : v.cells()) {
                grid[p.row()][p.col()] = v.id();
            }
        }
        List<String> lines = new ArrayList<>();
        for (char[] row : grid) {
            lines.add(new String(row));
        }
        return lines;
    }

    /**
     * Szöveges sorok értelmezése.
     *
     * @param lines a fájl sorai
     * @return az állás
     * @throws BoardFormatException formátum hiba esetén
     */
    public BoardSnapshot parse(List<String> lines) throws BoardFormatException {
        int rows = -1;
        int cols = -1;
        PlayerType turn = PlayerType.HUMAN;
        Map<Character, Direction> exits = new TreeMap<>();
        List<String> grid = new ArrayList<>();

        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] t = line.split("\\s+");
            String keyword = t[0].toLowerCase(Locale.ROOT);
            switch (keyword) {
                case "size" -> {
                    expectTokens(t, 3, "size <sorok> <oszlopok>");
                    rows = parsePositiveInt(t[1]);
                    cols = parsePositiveInt(t[2]);
                }
                case "exit" -> {
                    expectTokens(t, 3, "exit <jármű> <LEFT|RIGHT|UP|DOWN>");
                    if (t[1].length() != 1 || !Character.isLetter(t[1].charAt(0))) {
                        throw new BoardFormatException("Érvénytelen jármű azonosító a kijáratnál: " + t[1]);
                    }
                    Direction side = parseDirection(t[2]);
                    exits.put(Character.toUpperCase(t[1].charAt(0)), side);
                }
                case "turn" -> {
                    expectTokens(t, 2, "turn <HUMAN|AI>");
                    turn = parseTurn(t[1]);
                }
                default -> grid.add(line.replaceAll("\\s+", ""));
            }
        }
        if (rows < 0) {
            throw new BoardFormatException("Hiányzik a 'size <sorok> <oszlopok>' sor.");
        }
        Board board = buildBoard(rows, cols, grid, exits);
        for (PlayerType player : PlayerType.values()) {
            char hero = player.heroId();
            if (board.vehicle(hero).isEmpty()) {
                throw new BoardFormatException("Hiányzik a(z) " + hero + " céljármű a pályáról.");
            }
            if (board.exitOf(hero).isEmpty()) {
                throw new BoardFormatException("Hiányzik a(z) " + hero + " céljármű kijárata (exit sor).");
            }
        }
        return new BoardSnapshot(board, turn);
    }

    private static Board buildBoard(int rows, int cols, List<String> grid, Map<Character, Direction> exits)
            throws BoardFormatException {
        if (grid.size() != rows) {
            throw new BoardFormatException("A rács " + grid.size() + " sorból áll, de " + rows + " kellene.");
        }
        Map<Character, List<Position>> cellsById = new LinkedHashMap<>();
        for (int r = 0; r < rows; r++) {
            String line = grid.get(r);
            if (line.length() != cols) {
                throw new BoardFormatException("A rács " + (r + 1) + ". sora " + line.length()
                        + " karakter, de " + cols + " kellene: " + line);
            }
            for (int c = 0; c < cols; c++) {
                char ch = line.charAt(c);
                if (ch == EMPTY) {
                    continue;
                }
                if (!Character.isLetter(ch)) {
                    throw new BoardFormatException("Érvénytelen karakter a rácsban: '" + ch + "'");
                }
                cellsById.computeIfAbsent(Character.toUpperCase(ch), k -> new ArrayList<>())
                        .add(new Position(r, c));
            }
        }
        List<Vehicle> vehicles = new ArrayList<>();
        for (Map.Entry<Character, List<Position>> e : cellsById.entrySet()) {
            vehicles.add(toVehicle(e.getKey(), e.getValue()));
        }
        try {
            return new Board(rows, cols, vehicles, exits);
        } catch (IllegalArgumentException e) {
            throw new BoardFormatException("Érvénytelen pálya: " + e.getMessage(), e);
        }
    }

    private static Vehicle toVehicle(char id, List<Position> cells) throws BoardFormatException {
        if (cells.size() < Vehicle.MIN_LENGTH) {
            throw new BoardFormatException("A(z) " + id + " jármű hossza legalább " + Vehicle.MIN_LENGTH
                    + " kell legyen.");
        }
        Position first = cells.get(0);
        Optional<Orientation> orientation = straightLine(cells);
        if (orientation.isEmpty()) {
            throw new BoardFormatException("A(z) " + id + " jármű cellái nem egy egyenes, egybefüggő sávban vannak.");
        }
        return new Vehicle(id, first, cells.size(), orientation.get());
    }

    private static Optional<Orientation> straightLine(List<Position> cells) {
        Position first = cells.get(0);
        boolean horizontal = true;
        boolean vertical = true;
        for (int i = 0; i < cells.size(); i++) {
            Position p = cells.get(i);
            horizontal &= p.row() == first.row() && p.col() == first.col() + i;
            vertical &= p.col() == first.col() && p.row() == first.row() + i;
        }
        if (horizontal) {
            return Optional.of(Orientation.HORIZONTAL);
        }
        return vertical ? Optional.of(Orientation.VERTICAL) : Optional.empty();
    }

    private static void expectTokens(String[] tokens, int count, String usage) throws BoardFormatException {
        if (tokens.length != count) {
            throw new BoardFormatException("Hibás sor: '" + String.join(" ", tokens) + "', helyesen: " + usage);
        }
    }

    private static int parsePositiveInt(String text) throws BoardFormatException {
        try {
            int value = Integer.parseInt(text);
            if (value < 1) {
                throw new BoardFormatException("Pozitív egész számot vártam: " + text);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new BoardFormatException("Egész számot vártam: " + text, e);
        }
    }

    private static Direction parseDirection(String text) throws BoardFormatException {
        return Direction.parse(text)
                .orElseThrow(() -> new BoardFormatException("Ismeretlen kijárat oldal: " + text));
    }

    private static PlayerType parseTurn(String text) throws BoardFormatException {
        try {
            return PlayerType.valueOf(text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BoardFormatException("Ismeretlen játékos: " + text + " (HUMAN vagy AI)", e);
        }
    }
}
