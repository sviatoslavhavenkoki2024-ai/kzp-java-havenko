package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;

/**
 * Базовий тип заняття з розкладу (варіант 3). Містить спільні поля та інваріанти;
 * підтипи визначають вид заняття і потребу в ресурсах.
 *
 * <p>Ієрархія {@code sealed}: компілятор знає всі підтипи й перевіряє вичерпність
 * {@code switch} із зіставленням зі зразком.
 */
public abstract sealed class Lesson permits Lecture, Practice {

    /** Кількість обов'язкових полів у рядку CSV. */
    public static final int FIELD_COUNT = 5;

    private final String subject;
    private final String teacher;
    private final String day;
    private final int room;
    private final int durationMin;

    /**
     * Перевіряє спільні інваріанти всіх видів занять.
     *
     * @param subject     назва предмета, не порожня
     * @param teacher     викладач, не порожній
     * @param day         день тижня, не порожній
     * @param room        номер аудиторії, більший за 0
     * @param durationMin тривалість у хвилинах, більша за 0
     * @throws NullPointerException     якщо текстове поле null
     * @throws IllegalArgumentException якщо порушено інваріант
     */
    protected Lesson(String subject, String teacher, String day, int room, int durationMin) {
        // Перевірки виконуються під час обчислення аргументів this(...), тобто до створення
        // об'єкта: частково ініціалізований екземпляр не з'являється (SpotBugs CT_CONSTRUCTOR_THROW).
        this(requireText(subject, "subject"), requireText(teacher, "teacher"),
                requireText(day, "day"), requirePositive(room, "room"),
                requirePositive(durationMin, "durationMin"), true);
    }

    /* Приймає вже перевірені значення; параметр validated лише розрізняє сигнатури. */
    private Lesson(String subject, String teacher, String day, int room, int durationMin,
            boolean validated) {
        this.subject = subject;
        this.teacher = teacher;
        this.day = day;
        this.room = room;
        this.durationMin = durationMin;
    }

    /**
     * Створює заняття з рядка CSV {@code subject;teacher;day;room;durationMin[;kind]}.
     * Без шостого поля створюється лекція (сумісність із файлами ЛР № 1–2).
     *
     * @param line рядок CSV без заголовка
     * @return лекція або практичне заняття
     * @throws IllegalArgumentException якщо структура, число, вид або інваріант хибні
     */
    public static Lesson fromCsv(String line) {
        Objects.requireNonNull(line, "line");
        String[] f = line.split(";", -1);
        if (f.length != FIELD_COUNT && f.length != FIELD_COUNT + 1) {
            throw new IllegalArgumentException(
                    "очікувалось " + FIELD_COUNT + " полів, отримано " + f.length);
        }
        String subject = requireText(f[0], "subject");
        String teacher = requireText(f[1], "teacher");
        String day = requireText(f[2], "day");
        int room = parseInt(f[3], "room");
        int duration = parseInt(f[4], "durationMin");
        LessonKind kind = f.length == FIELD_COUNT ? LessonKind.LECTURE : LessonKind.parse(f[5]);
        return create(kind, subject, teacher, day, room, duration);
    }

    /**
     * Фабрика за видом заняття: єдине місце, де вид перетворюється на підтип.
     *
     * @param kind вид заняття
     * @param subject предмет
     * @param teacher викладач
     * @param day день
     * @param room аудиторія
     * @param durationMin тривалість
     * @return об'єкт відповідного підтипу
     */
    public static Lesson create(LessonKind kind, String subject, String teacher, String day,
            int room, int durationMin) {
        return switch (Objects.requireNonNull(kind, "kind")) {
            case LECTURE -> new Lecture(subject, teacher, day, room, durationMin);
            case PRACTICE -> new Practice(subject, teacher, day, room, durationMin);
        };
    }

    static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " не може бути null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("порожнє поле " + name);
        }
        return value.strip();
    }

    static int requirePositive(int value, String name) {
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

    /** @return вид заняття */
    public abstract LessonKind kind();

    /**
     * Поліморфна операція варіанта 3: потреба заняття в ресурсах аудиторії.
     *
     * @return кількість місць, комп'ютерів і проєкторів
     */
    public abstract ResourceNeed resourceNeed();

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

    /** @return пара «аудиторія – тривалість» */
    public RoomDuration roomDuration() {
        return new RoomDuration(room, durationMin);
    }

    /**
     * Рівність: однаковий підтип і всі спільні поля. {@code getClass()} не дає
     * вважати рівними лекцію й практику з однаковими полями.
     */
    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Lesson o = (Lesson) other;
        return room == o.room && durationMin == o.durationMin && subject.equals(o.subject)
                && teacher.equals(o.teacher) && day.equals(o.day);
    }

    /** Хеш-код, узгоджений з {@link #equals(Object)}. */
    @Override
    public final int hashCode() {
        return Objects.hash(getClass(), subject, teacher, day, room, durationMin);
    }

    /** Подання для звіту (формат ЛР № 1–2); не є форматом CSV. */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s (%s, %s, ауд. %d) - %d хв",
                subject, teacher, day, room, durationMin);
    }
}
