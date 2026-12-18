package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {

    @TempDir
    Path tmp;

    private final ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(outBuf, true, StandardCharsets.UTF_8);
    private final PrintStream err = new PrintStream(errBuf, true, StandardCharsets.UTF_8);

    @Test
    void helpModePrintsUsage() {
        assertEquals(0, Main.run(new String[] {"--help"}, out, err));
        assertTrue(outBuf.toString(StandardCharsets.UTF_8).contains("--input"));
    }

    @Test
    void versionModePrintsVersion() {
        assertEquals(0, Main.run(new String[] {"--version"}, out, err));
        assertTrue(outBuf.toString(StandardCharsets.UTF_8).strip().matches("\\d+\\.\\d+\\.\\d+\\+\\w+"));
    }

    @Test
    void normalModeWritesReportFile() throws Exception {
        Path in = tmp.resolve("in.csv");
        Path report = tmp.resolve("sub/report.txt");
        Files.writeString(in, "subject;teacher;day;room;durationMin\nБД;Коваль;Пн;10;90\n",
                StandardCharsets.UTF_8);
        int code = Main.run(new String[] {"--input", in.toString(), "--output", report.toString()},
                out, err);
        assertEquals(0, code);
        String text = Files.readString(report, StandardCharsets.UTF_8);
        assertTrue(text.contains("Кількість коректних записів: 1"));
        assertTrue(text.contains("Сумарна тривалість: 90 хв (1.50 год)"));
    }

    @Test
    void streamOptionsChangeQueries() throws Exception {
        Path in = tmp.resolve("in.csv");
        Path report = tmp.resolve("r.txt");
        Files.writeString(in, "subject;teacher;day;room;durationMin;kind;period\n"
                + "БД;Коваль;Середа;10;90;лекція;2\n", StandardCharsets.UTF_8);
        int code = Main.run(new String[] {"--input", in.toString(), "--output", report.toString(),
            "--day", "Середа", "--room", "10", "--top", "1"}, out, err);
        assertEquals(0, code);
        String text = Files.readString(report, StandardCharsets.UTF_8);
        assertTrue(text.contains("Заняття дня «Середа»: 1"));
        assertTrue(text.contains("Пошук за аудиторією 10: БД"));
        assertTrue(text.contains("Top-1"));
    }

    @Test
    void negativeTopIsRejected() {
        assertEquals(2, Main.run(new String[] {"--top", "-1"}, out, err));
        assertEquals(2, Main.run(new String[] {"--room", "abc"}, out, err));
    }

    @Test
    void exportFailureReturnsStorageError() throws Exception {
        Path in = tmp.resolve("in.csv");
        Files.writeString(in, "subject;teacher;day;room;durationMin;kind;period\n"
                + "БД;Коваль;Середа;10;90;лекція;2\n", StandardCharsets.UTF_8);
        Path dir = Files.createDirectory(tmp.resolve("export-dir"));
        int code = Main.run(new String[] {"--input", in.toString(), "--output",
            tmp.resolve("r.txt").toString(), "--export", dir.toString()}, out, err);
        assertEquals(3, code);
        assertTrue(errBuf.toString(StandardCharsets.UTF_8).contains("причина"));
    }

    @Test
    void missingFileReturnsError() {
        int code = Main.run(new String[] {"--input", tmp.resolve("nope.csv").toString()}, out, err);
        assertEquals(1, code);
        assertTrue(errBuf.toString(StandardCharsets.UTF_8).contains("Помилка"));
    }

    @Test
    void unknownArgumentReturnsUsageError() {
        assertEquals(2, Main.run(new String[] {"--bad"}, out, err));
    }
}
