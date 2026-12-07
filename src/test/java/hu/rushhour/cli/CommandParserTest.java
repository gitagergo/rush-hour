package hu.rushhour.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hu.rushhour.model.Direction;
import hu.rushhour.model.Move;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CommandParserTest {

    private final CommandParser parser = new CommandParser();

    @Test
    void parsesShortMove() {
        assertEquals(new Command.MoveCommand(new Move('A', Direction.RIGHT, 2)), parser.parse("A r 2"));
    }

    @Test
    void stepsDefaultToOne() {
        assertEquals(new Command.MoveCommand(new Move('C', Direction.DOWN, 1)), parser.parse("c le"));
    }

    @Test
    void parsesMoveKeywordAndLongDirectionNames() {
        assertEquals(new Command.MoveCommand(new Move('G', Direction.UP, 3)), parser.parse("move g up 3"));
        assertEquals(new Command.MoveCommand(new Move('B', Direction.LEFT, 1)), parser.parse("  lép B bal  "));
        assertEquals(new Command.MoveCommand(new Move('K', Direction.RIGHT, 1)), parser.parse("K jobb"));
    }

    @Test
    void rejectsInvalidMoves() {
        assertInvalid("A x 1", "irány");
        assertInvalid("AB r 1", "azonosító");
        assertInvalid("1 r 1", "azonosító");
        assertInvalid("A r két", "egész");
        assertInvalid("A r 0", "legalább 1");
        assertInvalid("A r 1 2", "Ismeretlen parancs");
        assertInvalid("foo", "Ismeretlen parancs");
        assertInvalid("   ", "Üres");
        assertInvalid(null, "Üres");
    }

    @Test
    void parsesSimpleCommands() {
        assertInstanceOf(Command.HelpCommand.class, parser.parse("help"));
        assertInstanceOf(Command.ShowCommand.class, parser.parse("SHOW"));
        assertInstanceOf(Command.QuitCommand.class, parser.parse("quit"));
        assertInstanceOf(Command.HighScoreCommand.class, parser.parse("highscore"));
    }

    @Test
    void parsesFileCommands() {
        assertEquals(new Command.SaveCommand(Path.of("a.json")), parser.parse("save a.json"));
        assertEquals(new Command.LoadCommand(Path.of("my save.json")), parser.parse("load my save.json"));
        assertEquals(new Command.ExportCommand(Path.of("out.txt")), parser.parse("export out.txt"));
        assertEquals(new Command.ImportCommand(Path.of("in.txt")), parser.parse("import in.txt"));
        assertInvalid("save", "fájl");
    }

    @Test
    void parsesListMoves() {
        assertEquals(new Command.ListMovesCommand('A'), parser.parse("moves a"));
        assertInvalid("moves", "Használat");
        assertInvalid("moves 12", "azonosító");
    }

    private void assertInvalid(String input, String expectedFragment) {
        Command command = parser.parse(input);
        Command.InvalidCommand invalid = assertInstanceOf(Command.InvalidCommand.class, command, input);
        assertTrue(invalid.reason().contains(expectedFragment), input + " -> " + invalid.reason());
    }
}
