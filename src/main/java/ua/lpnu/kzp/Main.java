package ua.lpnu.kzp;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/** Точка входу лабораторної роботи 1 (варіант 3, розклад занять). */
public final class Main {

    static final String DEFAULT_INPUT = "data/input.csv";
    static final String DEFAULT_OUTPUT = "out/report.txt";
    static final String DEFAULT_DAY = "Понеділок";
    static final String DEFAULT_EXPORT = "out/lessons.csv";
    static final int DEFAULT_ROOM = 112;

    private Main() {
    }

    public static void main(String[] args) {
        int code = run(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    /** Виконує програму; повертає код завершення (0 - успіх). */
    static int run(String[] args, PrintStream out, PrintStream err) {
        String input = DEFAULT_INPUT;
        String output = DEFAULT_OUTPUT;
        String day = DEFAULT_DAY;
        int room = DEFAULT_ROOM;
        int top = ScheduleQueries.DEFAULT_TOP;
        String export = DEFAULT_EXPORT;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help", "-h" -> {
                    out.println(help());
                    return 0;
                }
                case "--version", "-v" -> {
                    out.println(version());
                    return 0;
                }
                case "--input" -> {
                    if (i + 1 >= args.length) {
                        err.println("Помилка: після --input потрібно вказати шлях");
                        return 2;
                    }
                    input = args[++i];
                }
                case "--output" -> {
                    if (i + 1 >= args.length) {
                        err.println("Помилка: після --output потрібно вказати шлях");
                        return 2;
                    }
                    output = args[++i];
                }
                case "--export" -> {
                    if (i + 1 >= args.length) {
                        err.println("Помилка: після --export потрібно вказати шлях");
                        return 2;
                    }
                    export = args[++i];
                }
                case "--day", "--room", "--top" -> {
                    if (i + 1 >= args.length) {
                        err.println("Помилка: після " + args[i] + " потрібно вказати значення");
                        return 2;
                    }
                    String option = args[i];
                    String value = args[++i];
                    try {
                        switch (option) {
                            case "--day" -> day = value;
                            case "--room" -> room = Integer.parseInt(value);
                            default -> top = Integer.parseInt(value);
                        }
                    } catch (NumberFormatException e) {
                        err.println("Помилка: " + option + " очікує ціле число: " + value);
                        return 2;
                    }
                    if (top < 0) {
                        err.println("Помилка: --top не може бути від'ємним");
                        return 2;
                    }
                }
                default -> {
                    err.println("Невідомий аргумент: " + args[i]);
                    err.println(help());
                    return 2;
                }
            }
        }
        try {
            List<String> lines = Files.readAllLines(Path.of(input), StandardCharsets.UTF_8);
            ScheduleAnalyzer analyzer = ScheduleAnalyzer.analyze(lines);
            String report = analyzer.report(input, day, room, top)
                    + LessonStorage.exportAndVerify(analyzer.lessons(), Path.of(export));
            out.print(report);
            Path outPath = Path.of(output);
            Path parent = outPath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(outPath, report, StandardCharsets.UTF_8);
            out.println("Звіт збережено у файл: " + output);
            return 0;
        } catch (IOException e) {
            err.println("Помилка вводу-виводу: " + e.getMessage());
            return 1;
        } catch (DataStorageException e) {
            err.println("Помилка збереження: " + e.getMessage()
                    + (e.getCause() == null ? "" : " (причина: " + e.getCause() + ")"));
            return 3;
        }
    }

    static String help() {
        return """
                Використання: java -jar kzp-schedule-1.0.0.jar [--input <файл.csv>] [--output <звіт.txt>]
                  --help, -h       показати довідку
                  --version, -v    показати версію і номер збірки
                  --input <path>   вхідний CSV (типово data/input.csv)
                  --output <path>  файл звіту (типово out/report.txt)
                  --day <день>     день для фільтра (типово Понеділок)
                  --room <номер>   аудиторія для пошуку (типово 112)
                  --top <N>        кількість у top-N (типово 5, N >= 0)
                  --export <path>  CSV-експорт LessonRecord (типово out/lessons.csv)
                Коди завершення: 0 успіх, 1 ввід-вивід, 2 аргументи, 3 збереження CSV
                Формат CSV (UTF-8, роздільник ';'): subject;teacher;day;room;durationMin[;kind[;period]]
                kind: лекція | практика (типово лекція); period: номер пари 1..8""";
    }

    static String version() {
        Properties p = new Properties();
        InputStream in = Main.class.getResourceAsStream("/version.properties");
        if (in == null) {
            return "unknown";
        }
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            p.load(reader);
        } catch (IOException e) {
            return "unknown";
        }
        return p.getProperty("version", "unknown") + "+" + p.getProperty("build", "local");
    }
}
