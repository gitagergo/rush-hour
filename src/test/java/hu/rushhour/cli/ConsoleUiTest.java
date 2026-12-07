package hu.rushhour.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ConsoleUiTest {

    @Test
    void readsTrimmedLinesAndPrintsPrompt() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleUi ui = new ConsoleUi(new ByteArrayInputStream("  hello \n".getBytes(Charset.defaultCharset())),
                new PrintStream(out, true, Charset.defaultCharset()));

        assertEquals(Optional.of("hello"), ui.readLine("> "));
        assertEquals(Optional.empty(), ui.readLine("> "));
        ui.println("bye");

        String printed = out.toString(Charset.defaultCharset());
        assertTrue(printed.startsWith("> > bye"), printed);
    }

    @Test
    void wrapsIoErrors() {
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("boom");
            }
        };
        ConsoleUi ui = new ConsoleUi(broken, new PrintStream(new ByteArrayOutputStream(), true,
                Charset.defaultCharset()));

        assertThrows(UncheckedIOException.class, () -> ui.readLine(""));
    }
}
