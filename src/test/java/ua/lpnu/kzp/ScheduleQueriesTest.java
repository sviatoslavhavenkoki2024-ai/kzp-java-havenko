package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ScheduleQueriesTest {

    // 7 записів: дублікат ключа групування (Олексів ×3), межові пари 1 і 8,
    // однакова пара 4 у трьох предметів (перевірка другого критерію), обидва підтипи.
    private static final List<Lesson> LESSONS = List.of(
            new Lecture("Кросплатформні засоби програмування", "Олексів М. В.", "Понеділок", 301, 80, 1),
            new Practice("Кросплатформні засоби програмування", "Олексів М. В.", "Вівторок", 214, 80, 3),
            new Lecture("Бази даних", "Коваль І. П.", "Понеділок", 215, 80, 2),
            new Practice("Бази даних", "Коваль І. П.", "Четвер", 214, 80, 4),
            new Practice("Комп'ютерні мережі", "Ткач О. С.", "Середа", 112, 160, 4),
            new Lecture("Архітектура комп'ютера", "Олексів М. В.", "Понеділок", 118, 80, 4),
            new Lecture("Алгоритми, структури даних", "Гнатюк Р. В.", "П'ятниця", 305, 80, 8));

    @Test
    void filterByDayKeepsOrderAndIgnoresCase() {
        List<Lesson> monday = ScheduleQueries.byDay(LESSONS, " понеділок ");
        assertEquals(3, monday.size());
        assertEquals(List.of(301, 215, 118), monday.stream().map(Lesson::room).toList());
    }

    @Test
    void filterWithNoMatchesIsEmpty() {
        assertTrue(ScheduleQueries.byDay(LESSONS, "Неділя").isEmpty());
    }

    @Test
    void mapReturnsDistinctSortedSubjects() {
        assertEquals(List.of("Алгоритми, структури даних", "Архітектура комп'ютера", "Бази даних",
                "Комп'ютерні мережі", "Кросплатформні засоби програмування"),
                ScheduleQueries.subjectNames(LESSONS));
    }

    @Test
    void groupingCountsDuplicateTeachers() {
        Map<String, Long> byTeacher = ScheduleQueries.countByTeacher(LESSONS);
        assertEquals(Map.of("Олексів М. В.", 3L, "Коваль І. П.", 2L, "Ткач О. С.", 1L,
                "Гнатюк Р. В.", 1L), byTeacher);
        assertEquals("Гнатюк Р. В.", byTeacher.keySet().iterator().next());
    }

    @Test
    void periodStatistics() {
        IntSummaryStatistics st = ScheduleQueries.periodStatistics(LESSONS);
        assertEquals(7, st.getCount());
        assertEquals(1, st.getMin());
        assertEquals(8, st.getMax());
        assertEquals(26, st.getSum());
        assertEquals(26 / 7.0, st.getAverage(), 1e-9);
    }

    @Test
    void statisticsSkipLessonsWithoutPeriod() {
        List<Lesson> mixed = List.of(new Lecture("A", "B", "C", 1, 80),
                new Lecture("D", "E", "F", 2, 80, 5));
        IntSummaryStatistics st = ScheduleQueries.periodStatistics(mixed);
        assertEquals(1, st.getCount());
        assertEquals(5, st.getMin());
    }

    @Test
    void topFiveUsesSecondCriterionForEqualPeriods() {
        List<Lesson> top = ScheduleQueries.topByPeriod(LESSONS, 5);
        assertEquals(List.of("Алгоритми, структури даних", "Архітектура комп'ютера", "Бази даних",
                "Комп'ютерні мережі", "Кросплатформні засоби програмування"),
                top.stream().map(Lesson::subject).toList());
        assertEquals(List.of(8, 4, 4, 4, 3), top.stream().map(Lesson::period).toList());
    }

    @Test
    void topNBoundaries() {
        assertTrue(ScheduleQueries.topByPeriod(LESSONS, 0).isEmpty());
        assertEquals(7, ScheduleQueries.topByPeriod(LESSONS, 100).size());
        assertThrows(IllegalArgumentException.class, () -> ScheduleQueries.topByPeriod(LESSONS, -1));
    }

    @Test
    void optionalFoundAndMissing() {
        Optional<Lesson> found = ScheduleQueries.findByRoom(LESSONS, 214);
        assertTrue(found.isPresent());
        // Дві пари в 214: повертається перша за порядком входу.
        assertEquals(3, found.get().period());
        assertTrue(ScheduleQueries.findByRoom(LESSONS, 999).isEmpty());
        assertEquals("не знайдено",
                ScheduleQueries.findByRoom(LESSONS, 999).map(Lesson::subject).orElse("не знайдено"));
    }

    @Test
    void emptyInputGivesEmptyResults() {
        List<Lesson> none = List.of();
        assertTrue(ScheduleQueries.byDay(none, "Понеділок").isEmpty());
        assertTrue(ScheduleQueries.subjectNames(none).isEmpty());
        assertTrue(ScheduleQueries.countByTeacher(none).isEmpty());
        IntSummaryStatistics st = ScheduleQueries.periodStatistics(none);
        assertEquals(0, st.getCount());
        assertEquals(0.0, st.getAverage());
        assertEquals(Integer.MAX_VALUE, st.getMin());
        assertTrue(ScheduleQueries.topByPeriod(none, 5).isEmpty());
        assertTrue(ScheduleQueries.findByRoom(none, 112).isEmpty());
    }

    @Test
    void queriesDoNotModifyInput() {
        List<Lesson> input = new ArrayList<>(LESSONS);
        ScheduleQueries.topByPeriod(input, 3);
        ScheduleQueries.byDay(input, "Середа");
        assertEquals(LESSONS, input);
    }

    @Test
    void nestedGroupingByDayAndTeacher() {
        Map<String, Map<String, Long>> nested = ScheduleQueries.countByDayAndTeacher(LESSONS);
        assertEquals(Map.of("Коваль І. П.", 1L, "Олексів М. В.", 2L), nested.get("Понеділок"));
        assertEquals(5, nested.size());
    }

    @Test
    void streamIndicatorsEqualLoopIndicators() {
        // Еталон – циклова реалізація ЛР № 1–3.
        long sum = 0;
        int min = Integer.MAX_VALUE;
        Lesson longest = null;
        for (Lesson l : LESSONS) {
            sum += l.durationMin();
            min = Math.min(min, l.room());
            if (longest == null || l.durationMin() > longest.durationMin()) {
                longest = l;
            }
        }
        List<String> lines = new ArrayList<>();
        lines.add("subject;teacher;day;room;durationMin;kind;period");
        for (Lesson l : LESSONS) {
            lines.add(String.join(";", l.subject(), l.teacher(), l.day(), String.valueOf(l.room()),
                    String.valueOf(l.durationMin()), l.kind().label(), String.valueOf(l.period())));
        }
        ScheduleAnalyzer a = ScheduleAnalyzer.analyze(lines);
        assertEquals(sum, a.totalDuration());
        assertEquals(min, a.minRoom());
        assertSame(longest.getClass(), a.longest().getClass());
        assertEquals(longest, a.longest());
        assertEquals(LESSONS, a.lessons());
    }

    @Test
    void fromCsvValidatesPeriod() {
        assertEquals(8, Lesson.fromCsv("A;B;C;1;80;лекція;8").period());
        assertEquals(1, Lesson.fromCsv("A;B;C;1;80;лекція;1").period());
        assertThrows(IllegalArgumentException.class, () -> Lesson.fromCsv("A;B;C;1;80;лекція;0"));
        assertThrows(IllegalArgumentException.class, () -> Lesson.fromCsv("A;B;C;1;80;лекція;9"));
        assertThrows(IllegalArgumentException.class, () -> Lesson.fromCsv("A;B;C;1;80;лекція;x"));
        assertEquals(Lesson.NO_PERIOD, Lesson.fromCsv("A;B;C;1;80;лекція").period());
    }
}
