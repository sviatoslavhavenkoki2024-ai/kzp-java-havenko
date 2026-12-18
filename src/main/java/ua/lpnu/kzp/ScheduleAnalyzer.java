package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Розбір рядків CSV розкладу занять і обчислення показників варіанта 3.
 * Формат рядка: subject;teacher;day;room;durationMin
 */
public final class ScheduleAnalyzer {

    static final int FIELD_COUNT = 5;
    static final String HEADER = "subject;teacher;day;room;durationMin";

    private final List<String[]> validRows = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private long totalDuration;
    private int minRoom = Integer.MAX_VALUE;
    private String[] longest;

    /** Обробляє всі рядки файлу; перший рядок-заголовок пропускається. */
    public static ScheduleAnalyzer analyze(List<String> lines) {
        ScheduleAnalyzer analyzer = new ScheduleAnalyzer();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int lineNo = i + 1;
            if (line.isBlank() || (i == 0 && line.strip().equalsIgnoreCase(HEADER))) {
                continue;
            }
            analyzer.accept(line, lineNo);
        }
        return analyzer;
    }

    private void accept(String line, int lineNo) {
        String error = validate(line);
        if (error != null) {
            errors.add("рядок " + lineNo + ": " + error);
            return;
        }
        String[] f = line.split(";", -1);
        for (int k = 0; k < f.length; k++) {
            f[k] = f[k].strip();
        }
        int room = Integer.parseInt(f[3]);
        int duration = Integer.parseInt(f[4]);
        validRows.add(f);
        totalDuration += duration;
        minRoom = Math.min(minRoom, room);
        if (longest == null || duration > Integer.parseInt(longest[4])) {
            longest = f;
        }
    }

    /** Повертає опис помилки або null, якщо рядок коректний. */
    static String validate(String line) {
        String[] f = line.split(";", -1);
        if (f.length != FIELD_COUNT) {
            return "очікувалось " + FIELD_COUNT + " полів, отримано " + f.length;
        }
        String[] names = {"subject", "teacher", "day"};
        for (int k = 0; k < names.length; k++) {
            if (f[k].isBlank()) {
                return "порожнє поле " + names[k];
            }
        }
        String roomError = checkPositiveInt(f[3], "room");
        if (roomError != null) {
            return roomError;
        }
        return checkPositiveInt(f[4], "durationMin");
    }

    private static String checkPositiveInt(String raw, String name) {
        int value;
        try {
            value = Integer.parseInt(raw.strip());
        } catch (NumberFormatException e) {
            return "поле " + name + " не є цілим числом: '" + raw.strip() + "'";
        }
        if (value <= 0) {
            return "поле " + name + " має бути більшим за 0: " + value;
        }
        return null;
    }

    public int validCount() {
        return validRows.size();
    }

    public long totalDuration() {
        return totalDuration;
    }

    /** Найменший номер аудиторії або -1, якщо коректних записів немає. */
    public int minRoom() {
        return validRows.isEmpty() ? -1 : minRoom;
    }

    /** Опис найдовшого заняття або "немає". */
    public String longestLesson() {
        if (longest == null) {
            return "немає";
        }
        return String.format(Locale.ROOT, "%s (%s, %s, ауд. %s) - %s хв",
                longest[0], longest[1], longest[2], longest[3], longest[4]);
    }

    public List<String> errors() {
        return List.copyOf(errors);
    }

    /** Формує текст звіту. */
    public String report(String source) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Звіт: розклад занять (варіант 3) ===\n");
        sb.append("Джерело: ").append(source).append('\n');
        sb.append("Кількість коректних записів: ").append(validCount()).append('\n');
        sb.append(String.format(Locale.ROOT, "Сумарна тривалість: %d хв (%.2f год)%n",
                totalDuration(), totalDuration() / 60.0));
        sb.append("Найменший номер аудиторії: ")
                .append(validRows.isEmpty() ? "немає" : String.valueOf(minRoom())).append('\n');
        sb.append("Найдовше заняття: ").append(longestLesson()).append('\n');
        sb.append("Помилкові рядки: ").append(errors.size()).append('\n');
        for (String e : errors) {
            sb.append("  - ").append(e).append('\n');
        }
        return sb.toString();
    }
}
