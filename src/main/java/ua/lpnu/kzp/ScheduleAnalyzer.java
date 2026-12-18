package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import java.util.Locale;

/**
 * Читання списку рядків у об'єкти {@link Lesson} і обчислення показників варіанта 3.
 * Зовнішній API і формат звіту збережено з лабораторної роботи № 1.
 */
public final class ScheduleAnalyzer {

    private final Repository<Lesson> repository = new Repository<>();
    private final List<String> errors = new ArrayList<>();

    private ScheduleAnalyzer() {
    }

    /**
     * Обробляє всі рядки файлу; заголовок і порожні рядки пропускаються.
     *
     * @param lines рядки CSV
     * @return аналізатор з коректними заняттями й переліком помилок
     */
    public static ScheduleAnalyzer analyze(List<String> lines) {
        ScheduleAnalyzer analyzer = new ScheduleAnalyzer();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || (i == 0 && line.strip().startsWith("subject;"))) {
                continue;
            }
            try {
                // До списку потрапляє лише повністю перевірений об'єкт.
                analyzer.repository.add(Lesson.fromCsv(line));
            } catch (IllegalArgumentException e) {
                analyzer.errors.add("рядок " + (i + 1) + ": " + e.getMessage());
            }
        }
        return analyzer;
    }

    /**
     * Перевіряє рядок через {@link Lesson#fromCsv(String)}.
     *
     * @param line рядок CSV
     * @return опис помилки або {@code null}, якщо рядок коректний
     */
    static String validate(String line) {
        try {
            Lesson.fromCsv(line);
            return null;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    /** @return незмінна копія коректних занять */
    public List<Lesson> lessons() {
        return repository.all();
    }

    /** @return кількість коректних записів */
    public int validCount() {
        return repository.size();
    }

    /** @return сумарна тривалість у хвилинах */
    public long totalDuration() {
        return repository.all().stream().mapToLong(Lesson::durationMin).sum();
    }

    /** @return найменший номер аудиторії або -1, якщо записів немає */
    public int minRoom() {
        return repository.all().stream().mapToInt(Lesson::room).min().orElse(-1);
    }

    /** @return найдовше заняття (перше при рівності) або {@code null} */
    public Lesson longest() {
        // max() при рівності залишає перший елемент – як цикл у ЛР № 1–3.
        return repository.all().stream()
                .max(Comparator.comparingInt(Lesson::durationMin))
                .orElse(null);
    }

    /** @return опис найдовшого заняття або "немає" */
    public String longestLesson() {
        Lesson best = longest();
        return best == null ? "немає" : best.toString();
    }

    /**
     * Сумарна потреба в ресурсах: поліморфний виклик {@link Lesson#resourceNeed()}
     * без перевірок конкретного підтипу.
     *
     * @return сума потреб усіх занять
     */
    public ResourceNeed totalResourceNeed() {
        return repository.all().stream()
                .map(Lesson::resourceNeed)
                .reduce(ResourceNeed.NONE, ResourceNeed::plus);
    }

    /**
     * @param kind вид заняття
     * @return кількість занять цього виду
     */
    public long count(LessonKind kind) {
        return repository.all().stream().filter(l -> l.kind() == kind).count();
    }

    /**
     * Скорочене позначення підтипу. Демонструє sealed-ієрархію: switch без default,
     * компілятор перевіряє, що оброблено всі дозволені підтипи.
     *
     * @param lesson заняття
     * @return «Л» для лекції або «П» для практики
     */
    static String marker(Lesson lesson) {
        return switch (lesson) {
            case Lecture lecture -> "Л";
            case Practice practice -> "П";
        };
    }

    /** @return незмінна копія повідомлень про помилки */
    public List<String> errors() {
        return List.copyOf(errors);
    }

    /**
     * Формує текст звіту (формат ЛР № 1).
     *
     * @param source назва джерела даних
     * @return текст звіту
     */
    public String report(String source) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Звіт: розклад занять (варіант 3) ===\n");
        sb.append("Джерело: ").append(source).append('\n');
        sb.append("Кількість коректних записів: ").append(validCount()).append('\n');
        sb.append(String.format(Locale.ROOT, "Сумарна тривалість: %d хв (%.2f год)%n",
                totalDuration(), totalDuration() / 60.0));
        sb.append("Найменший номер аудиторії: ")
                .append((repository.size() == 0) ? "немає" : String.valueOf(minRoom())).append('\n');
        sb.append("Найдовше заняття: ").append(longestLesson()).append('\n');
        sb.append("Помилкові рядки: ").append(errors.size()).append('\n');
        for (String e : errors) {
            sb.append("  - ").append(e).append('\n');
        }
        // Розділ ЛР № 3 додається після незмінної частини звіту ЛР № 1–2.
        sb.append("Потреба в ресурсах:\n");
        for (LessonKind k : LessonKind.values()) {
            sb.append("  ").append(k.label()).append(": ").append(count(k)).append('\n');
        }
        for (Lesson l : repository.all()) {
            ResourceNeed n = l.resourceNeed();
            sb.append(String.format(Locale.ROOT, "  [%s] %s: місць %d, комп'ютерів %d, проєкторів %d%n",
                    marker(l), l.subject(), n.seats(), n.computers(), n.projectors()));
        }
        ResourceNeed t = totalResourceNeed();
        sb.append(String.format(Locale.ROOT, "  Разом: місць %d, комп'ютерів %d, проєкторів %d%n",
                t.seats(), t.computers(), t.projectors()));
        return sb.toString();
    }

    /**
     * Звіт ЛР № 4: попередній звіт + результати п'яти Stream-запитів і Optional-пошуку.
     *
     * @param source назва джерела
     * @param day день для фільтра
     * @param room аудиторія для пошуку
     * @param top кількість елементів top-N
     * @return текст звіту
     */
    public String report(String source, String day, int room, int top) {
        StringBuilder sb = new StringBuilder(report(source));
        sb.append("Запити Stream API:\n");
        List<Lesson> ofDay = ScheduleQueries.byDay(repository.all(), day);
        sb.append("  1) Заняття дня «").append(day).append("»: ").append(ofDay.size()).append('\n');
        ofDay.forEach(l -> sb.append("     - пара ").append(periodText(l)).append(": ")
                .append(l).append('\n'));
        sb.append("  2) Предмети: ")
                .append(String.join(", ", ScheduleQueries.subjectNames(repository.all()))).append('\n');
        sb.append("  3) Кількість занять за викладачем:\n");
        ScheduleQueries.countByTeacher(repository.all()).forEach((teacher, n) ->
                sb.append("     ").append(teacher).append(": ").append(n).append('\n'));
        IntSummaryStatistics st = ScheduleQueries.periodStatistics(repository.all());
        sb.append(st.getCount() == 0
                ? "  4) Номер пари: немає даних\n"
                : String.format(Locale.ROOT,
                        "  4) Номер пари: кількість %d, мін %d, макс %d, середнє %.2f%n",
                        st.getCount(), st.getMin(), st.getMax(), st.getAverage()));
        sb.append("  5) Top-").append(top).append(" (пара ↓, предмет ↑):\n");
        ScheduleQueries.topByPeriod(repository.all(), top).forEach(l -> sb.append("     - пара ")
                .append(l.period()).append(": ").append(l.subject()).append('\n'));
        Optional<Lesson> found = ScheduleQueries.findByRoom(repository.all(), room);
        sb.append("  Пошук за аудиторією ").append(room).append(": ")
                .append(found.map(Lesson::toString).orElse("не знайдено")).append('\n');
        sb.append("  * День → викладач → кількість:\n");
        Map<String, Map<String, Long>> nested = ScheduleQueries.countByDayAndTeacher(repository.all());
        nested.forEach((d, byTeacher) -> sb.append("     ").append(d).append(": ")
                .append(byTeacher).append('\n'));
        return sb.toString();
    }

    private static String periodText(Lesson l) {
        return l.hasPeriod() ? String.valueOf(l.period()) : "?";
    }
}
