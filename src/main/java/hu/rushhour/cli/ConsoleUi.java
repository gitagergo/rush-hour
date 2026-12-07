package hu.rushhour.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.util.Objects;
import java.util.Optional;

/**
 * Egyszerű konzolos felhasználói felület: sorok beolvasása és szöveg kiírása.
 * A be- és kimenet tetszőleges stream lehet, így a játékmenet tesztelhető.
 */
public final class ConsoleUi {

    private final BufferedReader in;
    private final PrintStream out;

    /**
     * Új konzolos felület.
     *
     * @param in bemenet
     * @param out kimenet
     */
    public ConsoleUi(InputStream in, PrintStream out) {
        this.in = new BufferedReader(new InputStreamReader(Objects.requireNonNull(in, "in"),
                Charset.defaultCharset()));
        this.out = Objects.requireNonNull(out, "out");
    }

    /**
     * Szöveg kiírása új sorral.
     *
     * @param text szöveg
     */
    public void println(String text) {
        out.println(text);
    }

    /**
     * Prompt kiírása és egy sor beolvasása.
     *
     * @param prompt a kiírandó prompt
     * @return a beolvasott sor (levágott szóközökkel), vagy üres, ha a bemenet véget ért
     */
    public Optional<String> readLine(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            String line = in.readLine();
            return Optional.ofNullable(line).map(String::trim);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
