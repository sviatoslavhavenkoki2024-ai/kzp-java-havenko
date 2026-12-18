package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Запис розкладу для збереження в CSV (варіант 3): предмет, викладач, день, пара,
 * аудиторія. Ключ запису – предмет + день + пара.
 */
public final class LessonRecord {

    /** Кількість стовпців CSV. */
    public static final int COLUMN_COUNT = 5;

    @CsvColumn("предмет")
    private final String subject;
    @CsvColumn("викладач")
    private final String teacher;
    @CsvColumn("день")
    private final String day;
    @CsvColumn("пара")
    private final int period;
    @CsvColumn("аудиторія")
    private final int room;

    /**
     * Ключ запису.
     *
     * @param subject предмет
     * @param day день
     * @param period пара
     */
    public record Key(String subject, String day, int period) {
    }

    /**
     * Створює перевірений запис.
     *
     * @param subject предмет, не порожній
     * @param teacher викладач, не порожній
     * @param day день, не порожній
     * @param period номер пари 1..8
     * @param room аудиторія, більша за 0
     * @throws NullPointerException якщо текстове поле null
     * @throws IllegalArgumentException якщо порушено інваріант
     */
    public LessonRecord(String subject, String teacher, String day, int period, int room) {
        this.subject = Lesson.requireText(subject, "subject");
        this.teacher = Lesson.requireText(teacher, "teacher");
        this.day = Lesson.requireText(day, "day");
        this.period = Lesson.requirePeriodInRange(period);
        this.room = Lesson.requirePositive(room, "room");
    }

    /**
     * Перетворює заняття моделі на запис для збереження.
     *
     * @param lesson заняття з номером пари
     * @return запис
     * @throws IllegalArgumentException якщо в занятті не вказано пару
     */
    public static LessonRecord of(Lesson lesson) {
        return new LessonRecord(lesson.subject(), lesson.teacher(), lesson.day(), lesson.period(),
                lesson.room());
    }

    /**
     * Створює запис із одного CSV-запису (може займати кілька фізичних рядків).
     *
     * @param csv текст запису
     * @return запис
     * @throws DataStorageException якщо формат, число чи інваріант хибні
     */
    public static LessonRecord fromCsv(String csv) throws DataStorageException {
        return fromFields(CsvParser.parse(csv));
    }

    /**
     * Створює запис із розібраних полів у порядку {@link CsvExporter#header(Class)}:
     * день, пара, аудиторія, предмет, викладач (сортування за Java-назвами полів).
     *
     * @param f значення полів
     * @return запис
     * @throws DataStorageException якщо кількість полів, число чи інваріант хибні
     */
    public static LessonRecord fromFields(List<String> f) throws DataStorageException {
        if (f.size() != COLUMN_COUNT) {
            throw new DataStorageException(
                    "очікувалось " + COLUMN_COUNT + " CSV-полів, отримано " + f.size());
        }
        try {
            return new LessonRecord(f.get(3), f.get(4), f.get(0),
                    Integer.parseInt(f.get(1).strip()), Integer.parseInt(f.get(2).strip()));
        } catch (IllegalArgumentException e) {
            // NumberFormatException теж є IllegalArgumentException; cause зберігаємо.
            throw new DataStorageException("некоректний запис заняття: " + e.getMessage(), e);
        }
    }

    /**
     * Читає CSV-файл, перевіряє заголовок і відновлює записи.
     *
     * @param path шлях до файлу UTF-8
     * @return відновлені записи
     * @throws DataStorageException якщо файл, заголовок або запис хибні
     */
    public static List<LessonRecord> readAll(Path path) throws DataStorageException {
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataStorageException("не вдалося прочитати CSV: " + path, e);
        }
        List<List<String>> rows = CsvParser.parseDocument(text);
        if (rows.isEmpty()) {
            throw new DataStorageException("CSV порожній: немає заголовка");
        }
        List<String> expected = CsvExporter.header(LessonRecord.class);
        if (!rows.get(0).equals(expected)) {
            throw new DataStorageException("неочікуваний заголовок: " + rows.get(0));
        }
        List<LessonRecord> result = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            try {
                result.add(fromFields(rows.get(i)));
            } catch (DataStorageException e) {
                throw new DataStorageException("CSV-запис " + i + ": " + e.getMessage(), e);
            }
        }
        return List.copyOf(result);
    }

    /** @return ключ «предмет + день + пара» */
    public Key key() {
        return new Key(subject, day, period);
    }

    /** @return предмет */
    public String subject() {
        return subject;
    }

    /** @return викладач */
    public String teacher() {
        return teacher;
    }

    /** @return день */
    public String day() {
        return day;
    }

    /** @return номер пари */
    public int period() {
        return period;
    }

    /** @return аудиторія */
    public int room() {
        return room;
    }

    /** Рівність за всіма полями – потрібна для перевірки round-trip. */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof LessonRecord r)) {
            return false;
        }
        return period == r.period && room == r.room && subject.equals(r.subject)
                && teacher.equals(r.teacher) && day.equals(r.day);
    }

    /** Хеш-код, узгоджений з {@link #equals(Object)}. */
    @Override
    public int hashCode() {
        return Objects.hash(subject, teacher, day, period, room);
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s, %s, %s, пара %d, ауд. %d",
                subject, teacher, day, period, room);
    }
}
