package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Збереження занять у CSV і перевірка round-trip (ЛР № 5). */
public final class LessonStorage {

    private LessonStorage() {
    }

    /**
     * Перетворює заняття з номером пари на {@link LessonRecord}, зберігає їх у
     * {@link Repository}, експортує в CSV, читає назад і порівнює.
     *
     * @param lessons коректні заняття
     * @param path файл CSV
     * @return розділ звіту про збереження
     * @throws DataStorageException якщо запис, читання або round-trip не вдалися
     */
    public static String exportAndVerify(List<Lesson> lessons, Path path)
            throws DataStorageException {
        Repository<LessonRecord> repo = new Repository<>();
        lessons.stream().filter(Lesson::hasPeriod).map(LessonRecord::of).forEach(repo::add);
        CsvExporter.write(path, LessonRecord.class, repo.all());
        List<LessonRecord> restored = LessonRecord.readAll(path);
        boolean same = repo.all().equals(restored);
        if (!same) {
            throw new DataStorageException("round-trip: відновлені записи відрізняються");
        }
        long physicalLines;
        try {
            physicalLines = Files.readAllLines(path, StandardCharsets.UTF_8).size();
        } catch (IOException e) {
            throw new DataStorageException("не вдалося прочитати CSV: " + path, e);
        }
        StringBuilder sb = new StringBuilder("Збереження CSV:\n");
        sb.append("  Файл: ").append(path).append(" (UTF-8)\n");
        sb.append("  Заголовок: ").append(String.join(",", CsvExporter.header(LessonRecord.class)))
                .append('\n');
        sb.append(String.format(Locale.ROOT,
                "  Записів у сховищі: %d, пропущено без пари: %d%n",
                repo.size(), lessons.size() - repo.size()));
        sb.append(String.format(Locale.ROOT, "  Фізичних рядків CSV: %d, відновлено об'єктів: %d%n",
                physicalLines, restored.size()));
        sb.append("  Round-trip: так\n");
        Optional<LessonRecord> first = repo.all().stream().findFirst();
        first.ifPresent(r -> sb.append("  Пошук за ключем ").append(r.key()).append(": ")
                .append(repo.find(x -> x.key().equals(r.key())).size()).append(" запис(ів)\n"));
        return sb.toString();
    }
}
