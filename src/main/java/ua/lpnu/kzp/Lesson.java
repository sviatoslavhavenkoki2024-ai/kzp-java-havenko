package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;

/**
 * Заняття з розкладу (варіант 3). Об'єкт незмінний: усі поля {@code private final},
 * сеттерів немає, інваріанти перевіряються в конструкторі.
 */
public final class Lesson {

    /** Кількість полів у рядку CSV. */
    public static final int FIELD_COUNT = 5;

    private final String subject;
    private final String teacher;
    private final String day;
    private final int room;
    private final int durationMin;

    /**
     * Створює коректне заняття.
     *
     * @param subject     назва предмета, не порожня
     * @param teacher     викладач, не порожній
     * @param day         день тижня, не порожній
     * @param room        номер аудиторії, більший за 0
     * @param durationMin тривалість у хвилинах, більша за 0
     * @throws NullPointerException     якщо текстове поле null
     * @throws IllegalArgumentException якщо порушено інваріант
     */
    public Lesson(String subject, String teacher, String day, int room, int durationMin) {
        this.subject = requireText(subject, "subject");
        this.teacher = requireText(teacher, "teacher");
        this.day = requireText(day, "day");
        this.room = requirePositive(room, "room");
        this.durationMin = requirePositive(durationMin, "durationMin");
    }

    /**
     * Створює заняття з одного рядка CSV {@code subject;teacher;day;room;durationMin}.
     * Номер рядка до повідомлення додає цикл читання.
     *
     * @param line рядок CSV без заголовка
     * @return коректне заняття
     * @throws IllegalArgumentException якщо структура, число або інваріант хибні
     */
    public static Lesson fromCsv(String line) {
        Objects.requireNonNull(line, "line");
        String[] f = line.split(";", -1);
        if (f.length != FIELD_COUNT) {
            throw new IllegalArgumentException(
                    "очікувалось " + FIELD_COUNT + " полів, отримано " + f.length);
        }
        // Текстові поля перевіряємо до чисел, щоб порядок повідомлень збігався з ЛР № 1.
        String subject = requireText(f[0], "subject");
        String teacher = requireText(f[1], "teacher");
        String day = requireText(f[2], "day");
        int room = parseInt(f[3], "room");
        int duration = parseInt(f[4], "durationMin");
        return new Lesson(subject, teacher, day, room, duration);
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " не може бути null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("порожнє поле " + name);
        }
        return value.strip();
    }

    private static int requirePositive(int value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException("поле " + name + " має бути більшим за 0: " + value);
        }
        return value;
    }

    private static int parseInt(String raw, String name) {
        try {
            return Integer.parseInt(raw.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "поле " + name + " не є цілим числом: '" + raw.strip() + "'", e);
        }
    }

    /** @return назва предмета */
    public String subject() {
        return subject;
    }

    /** @return викладач */
    public String teacher() {
        return teacher;
    }

    /** @return день тижня */
    public String day() {
        return day;
    }

    /** @return номер аудиторії */
    public int room() {
        return room;
    }

    /** @return тривалість у хвилинах */
    public int durationMin() {
        return durationMin;
    }

    /** @return пара «аудиторія – тривалість» як незмінне значення */
    public RoomDuration roomDuration() {
        return new RoomDuration(room, durationMin);
    }

    /** Подання для звіту й налагодження; не є форматом CSV. */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s (%s, %s, ауд. %d) - %d хв",
                subject, teacher, day, room, durationMin);
    }
}
