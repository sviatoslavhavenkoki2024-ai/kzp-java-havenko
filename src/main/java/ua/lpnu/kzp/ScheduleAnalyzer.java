package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Читання списку рядків у об'єкти {@link Lesson} і обчислення показників варіанта 3.
 * Зовнішній API і формат звіту збережено з лабораторної роботи № 1.
 */
public final class ScheduleAnalyzer {

    static final String HEADER = "subject;teacher;day;room;durationMin";

    private final List<Lesson> lessons = new ArrayList<>();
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
            if (line.isBlank() || (i == 0 && line.strip().equalsIgnoreCase(HEADER))) {
                continue;
            }
            try {
                // До списку потрапляє лише повністю перевірений об'єкт.
                analyzer.lessons.add(Lesson.fromCsv(line));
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
        return List.copyOf(lessons);
    }

    /** @return кількість коректних записів */
    public int validCount() {
        return lessons.size();
    }

    /** @return сумарна тривалість у хвилинах */
    public long totalDuration() {
        long sum = 0;
        for (Lesson l : lessons) {
            sum += l.durationMin();
        }
        return sum;
    }

    /** @return найменший номер аудиторії або -1, якщо записів немає */
    public int minRoom() {
        int min = Integer.MAX_VALUE;
        for (Lesson l : lessons) {
            min = Math.min(min, l.room());
        }
        return lessons.isEmpty() ? -1 : min;
    }

    /** @return найдовше заняття (перше при рівності) або {@code null} */
    public Lesson longest() {
        Lesson best = null;
        for (Lesson l : lessons) {
            if (best == null || l.durationMin() > best.durationMin()) {
                best = l;
            }
        }
        return best;
    }

    /** @return опис найдовшого заняття або "немає" */
    public String longestLesson() {
        Lesson best = longest();
        return best == null ? "немає" : best.toString();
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
                .append(lessons.isEmpty() ? "немає" : String.valueOf(minRoom())).append('\n');
        sb.append("Найдовше заняття: ").append(longestLesson()).append('\n');
        sb.append("Помилкові рядки: ").append(errors.size()).append('\n');
        for (String e : errors) {
            sb.append("  - ").append(e).append('\n');
        }
        return sb.toString();
    }
}
