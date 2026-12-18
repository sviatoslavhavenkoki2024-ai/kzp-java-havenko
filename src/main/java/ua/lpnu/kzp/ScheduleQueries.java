package ua.lpnu.kzp;

import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * П'ять запитів Stream API та Optional-пошук для варіанта 3 («Розклад занять»).
 * Методи не змінюють вхідну колекцію й працюють через спільний тип {@link Lesson}.
 */
public final class ScheduleQueries {

    /** Кількість елементів top-N у звіті. */
    public static final int DEFAULT_TOP = 5;

    /**
     * Складений компаратор top-N: спочатку пізніші пари (номер пари за спаданням),
     * за однакової пари – предмет за алфавітом.
     */
    public static final Comparator<Lesson> BY_PERIOD_DESC_THEN_SUBJECT =
            Comparator.comparingInt(Lesson::period).reversed()
                    .thenComparing(Lesson::subject);

    private ScheduleQueries() {
    }

    /**
     * Запит 1 (filter): заняття визначеного дня.
     *
     * @param lessons заняття
     * @param day день тижня (без урахування регістру й крайніх пробілів)
     * @return заняття цього дня в початковому порядку
     */
    public static List<Lesson> byDay(List<? extends Lesson> lessons, String day) {
        String wanted = Objects.requireNonNull(day, "day").strip().toLowerCase(Locale.ROOT);
        return lessons.stream()
                .filter(l -> l.day().toLowerCase(Locale.ROOT).equals(wanted))
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Запит 2 (map): назви предметів без повторів в алфавітному порядку.
     *
     * @param lessons заняття
     * @return відсортовані унікальні назви предметів
     */
    public static List<String> subjectNames(List<? extends Lesson> lessons) {
        return lessons.stream()
                .map(Lesson::subject)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Запит 3 (groupingBy): кількість занять за викладачем.
     *
     * @param lessons заняття
     * @return викладач → кількість занять, ключі в алфавітному порядку
     */
    public static Map<String, Long> countByTeacher(List<? extends Lesson> lessons) {
        return lessons.stream()
                .collect(Collectors.groupingBy(Lesson::teacher, TreeMap::new,
                        Collectors.counting()));
    }

    /**
     * Запит 4 (summarizingInt): статистика номера пари для занять із вказаною парою.
     *
     * @param lessons заняття
     * @return кількість, мінімум, максимум, сума й середнє номерів пар
     */
    public static IntSummaryStatistics periodStatistics(List<? extends Lesson> lessons) {
        return lessons.stream()
                .filter(Lesson::hasPeriod)
                .collect(Collectors.summarizingInt(Lesson::period));
    }

    /**
     * Запит 5 (sorted + limit): перші N занять за {@link #BY_PERIOD_DESC_THEN_SUBJECT}.
     *
     * @param lessons заняття
     * @param n кількість, не від'ємна; 0 дає порожній список
     * @return не більше N занять із вказаною парою
     * @throws IllegalArgumentException якщо {@code n < 0}
     */
    public static List<Lesson> topByPeriod(List<? extends Lesson> lessons, int n) {
        if (n < 0) {
            throw new IllegalArgumentException("N не може бути від'ємним: " + n);
        }
        return lessons.stream()
                .filter(Lesson::hasPeriod)
                .sorted(BY_PERIOD_DESC_THEN_SUBJECT)
                .limit(n)
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Optional-пошук: перше заняття в аудиторії.
     *
     * @param lessons заняття
     * @param room номер аудиторії
     * @return знайдене заняття або {@link Optional#empty()}
     */
    public static Optional<Lesson> findByRoom(List<? extends Lesson> lessons, int room) {
        return lessons.stream()
                .filter(l -> l.room() == room)
                .map(Lesson.class::cast)
                .findFirst();
    }

    /**
     * Завдання із зірочкою: дворівневе групування «день → викладач → кількість».
     *
     * @param lessons заняття
     * @return вкладені впорядковані карти
     */
    public static Map<String, Map<String, Long>> countByDayAndTeacher(
            List<? extends Lesson> lessons) {
        return lessons.stream()
                .collect(Collectors.groupingBy(Lesson::day, TreeMap::new,
                        Collectors.groupingBy(Lesson::teacher, TreeMap::new,
                                Collectors.counting())));
    }
}
