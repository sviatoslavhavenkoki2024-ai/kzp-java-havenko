package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ScheduleAnalyzerTest {

    private static final List<String> SAMPLE = List.of(
            "subject;teacher;day;room;durationMin",
            "Кросплатформні засоби програмування;Олексів М. В.;Понеділок;301;80",
            "Бази даних;Коваль І. П.;Вівторок;215;80",
            "Комп'ютерні мережі;Ткач О. С.;Середа;112;160",
            "Вища математика;;Четвер;401;80",
            "Фізика;Гнатюк Р. В.;П'ятниця;abc;80");

    @Test
    void countsOnlyValidRecords() {
        assertEquals(3, ScheduleAnalyzer.analyze(SAMPLE).validCount());
    }

    @Test
    void sumsDuration() {
        assertEquals(320, ScheduleAnalyzer.analyze(SAMPLE).totalDuration());
    }

    @Test
    void findsMinRoom() {
        assertEquals(112, ScheduleAnalyzer.analyze(SAMPLE).minRoom());
    }

    @Test
    void findsLongestLesson() {
        assertTrue(ScheduleAnalyzer.analyze(SAMPLE).longestLesson().startsWith("Комп'ютерні мережі"));
    }

    @Test
    void reportsErrorsWithLineNumbers() {
        List<String> errors = ScheduleAnalyzer.analyze(SAMPLE).errors();
        assertEquals(2, errors.size());
        assertTrue(errors.get(0).startsWith("рядок 5: порожнє поле teacher"));
        assertTrue(errors.get(1).startsWith("рядок 6: поле room"));
    }

    @Test
    void validatesFieldCountAndPositiveNumbers() {
        assertTrue(ScheduleAnalyzer.validate("a;b;c;1").contains("5 полів"));
        assertTrue(ScheduleAnalyzer.validate("a;b;c;1;0").contains("більшим за 0"));
        assertTrue(ScheduleAnalyzer.validate("a;b;c;-3;10").contains("room"));
        assertNull(ScheduleAnalyzer.validate("a;b;c;1;1"));
    }

    @Test
    void emptyInputGivesZeroIndicators() {
        ScheduleAnalyzer a = ScheduleAnalyzer.analyze(List.of());
        assertEquals(0, a.validCount());
        assertEquals(0, a.totalDuration());
        assertEquals(-1, a.minRoom());
        assertEquals("немає", a.longestLesson());
    }
}
