package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Читання списку рядків у об'єкти {@link Lesson} і обчислення показників варіанта 3.
 * Зовнішній API і формат звіту збережено з лабораторної роботи № 1.
 */
public final class ScheduleAnalyzer {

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
            if (line.isBlank() || (i == 0 && line.strip().startsWith("subject;"))) {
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

    /**
     * Сумарна потреба в ресурсах: поліморфний виклик {@link Lesson#resourceNeed()}
     * без перевірок конкретного підтипу.
     *
     * @return сума потреб усіх занять
     */
    public ResourceNeed totalResourceNeed() {
        ResourceNeed total = ResourceNeed.NONE;
        for (Lesson l : lessons) {
            total = total.plus(l.resourceNeed());
        }
        return total;
    }

    /**
     * @param kind вид заняття
     * @return кількість занять цього виду
     */
    public long count(LessonKind kind) {
        long n = 0;
        for (Lesson l : lessons) {
            if (l.kind() == kind) {
                n++;
            }
        }
        return n;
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
                .append(lessons.isEmpty() ? "немає" : String.valueOf(minRoom())).append('\n');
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
        for (Lesson l : lessons) {
            ResourceNeed n = l.resourceNeed();
            sb.append(String.format(Locale.ROOT, "  [%s] %s: місць %d, комп'ютерів %d, проєкторів %d%n",
                    marker(l), l.subject(), n.seats(), n.computers(), n.projectors()));
        }
        ResourceNeed t = totalResourceNeed();
        sb.append(String.format(Locale.ROOT, "  Разом: місць %d, комп'ютерів %d, проєкторів %d%n",
                t.seats(), t.computers(), t.projectors()));
        return sb.toString();
    }
}
