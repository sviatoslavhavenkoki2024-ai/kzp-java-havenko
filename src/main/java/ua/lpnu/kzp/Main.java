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
                default -> {
                    err.println("Невідомий аргумент: " + args[i]);
                    err.println(help());
                    return 2;
                }
            }
        }
        try {
            List<String> lines = Files.readAllLines(Path.of(input), StandardCharsets.UTF_8);
            String report = ScheduleAnalyzer.analyze(lines).report(input);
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
        }
    }

    static String help() {
        return """
                Використання: java -jar kzp-schedule-1.0.0.jar [--input <файл.csv>] [--output <звіт.txt>]
                  --help, -h       показати довідку
                  --version, -v    показати версію і номер збірки
                  --input <path>   вхідний CSV (типово data/input.csv)
                  --output <path>  файл звіту (типово out/report.txt)
                Формат CSV (UTF-8, роздільник ';'): subject;teacher;day;room;durationMin[;kind]
                kind: лекція | практика (типово лекція)""";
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
