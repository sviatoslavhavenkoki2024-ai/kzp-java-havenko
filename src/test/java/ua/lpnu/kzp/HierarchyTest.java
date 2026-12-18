package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HierarchyTest {

    private final Lesson lecture = new Lecture("Бази даних", "Коваль І. П.", "Вівторок", 215, 80);
    private final Lesson practice = new Practice("Бази даних", "Коваль І. П.", "Вівторок", 215, 80);

    @Test
    void subtypesReportTheirKind() {
        assertSame(LessonKind.LECTURE, lecture.kind());
        assertSame(LessonKind.PRACTICE, practice.kind());
    }

    @Test
    void resourceNeedDiffersBySubtype() {
        assertEquals(new ResourceNeed(60, 0, 1), lecture.resourceNeed());
        assertEquals(new ResourceNeed(16, 16, 0), practice.resourceNeed());
    }

    @Test
    void polymorphicCollectionSumsWithoutTypeChecks() {
        List<Lesson> all = List.of(lecture, practice, new Lecture("A", "B", "C", 1, 1));
        ResourceNeed total = ResourceNeed.NONE;
        for (Lesson l : all) {
            total = total.plus(l.resourceNeed());
        }
        assertEquals(new ResourceNeed(136, 16, 2), total);
    }

    @Test
    void practiceHasOwnDurationRule() {
        assertEquals(160, new Practice("S", "T", "D", 1, 160).durationMin());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new Practice("S", "T", "D", 1, 161));
        assertTrue(e.getMessage().contains("160"));
        // Для лекції такого обмеження немає.
        assertEquals(161, new Lecture("S", "T", "D", 1, 161).durationMin());
    }

    @Test
    void baseInvariantsApplyToEverySubtype() {
        assertThrows(IllegalArgumentException.class, () -> new Practice("S", "", "D", 1, 10));
        assertThrows(IllegalArgumentException.class, () -> new Practice("S", "T", "D", 0, 10));
        assertThrows(NullPointerException.class, () -> new Practice(null, "T", "D", 1, 10));
    }

    @Test
    void enumParsesLabelsAndNames() {
        assertSame(LessonKind.LECTURE, LessonKind.parse("лекція"));
        assertSame(LessonKind.PRACTICE, LessonKind.parse(" Практика "));
        assertSame(LessonKind.PRACTICE, LessonKind.parse("PRACTICE"));
        assertThrows(IllegalArgumentException.class, () -> LessonKind.parse("семінар"));
        assertEquals("лекція", LessonKind.LECTURE.label());
        assertEquals(2, LessonKind.values().length);
    }

    @Test
    void fromCsvChoosesSubtypeByKindField() {
        assertInstanceOf(Practice.class, Lesson.fromCsv("A;B;C;1;80;практика"));
        assertInstanceOf(Lecture.class, Lesson.fromCsv("A;B;C;1;80;лекція"));
        // П'ять полів – формат ЛР № 1–2, створюється лекція.
        assertInstanceOf(Lecture.class, Lesson.fromCsv("A;B;C;1;80"));
        assertThrows(IllegalArgumentException.class, () -> Lesson.fromCsv("A;B;C;1;80;семінар"));
        assertThrows(IllegalArgumentException.class, () -> Lesson.fromCsv("A;B;C;1;80;лекція;x"));
    }

    @Test
    void equalsAndHashCodeWorkInHashSet() {
        Set<Lesson> set = new HashSet<>();
        set.add(lecture);
        set.add(new Lecture("Бази даних", "Коваль І. П.", "Вівторок", 215, 80));
        set.add(practice);
        // Однакова лекція не дублюється; практика з тими самими полями – інший об'єкт.
        assertEquals(2, set.size());
        assertTrue(set.contains(new Practice("Бази даних", "Коваль І. П.", "Вівторок", 215, 80)));
    }

    @Test
    void equalsContract() {
        Lesson copy = new Lecture("Бази даних", "Коваль І. П.", "Вівторок", 215, 80);
        assertEquals(lecture, lecture);
        assertEquals(lecture, copy);
        assertEquals(copy, lecture);
        assertEquals(lecture.hashCode(), copy.hashCode());
        assertNotEquals(lecture, practice);
        assertNotEquals(lecture, null);
        assertNotEquals(lecture, new Lecture("Бази даних", "Коваль І. П.", "Вівторок", 215, 160));
    }

    @Test
    void hashMapCountsByLesson() {
        Map<Lesson, Integer> weeks = new HashMap<>();
        weeks.merge(lecture, 1, Integer::sum);
        weeks.merge(new Lecture("Бази даних", "Коваль І. П.", "Вівторок", 215, 80), 1, Integer::sum);
        assertEquals(2, weeks.get(lecture));
    }

    @Test
    void sealedSwitchMarksSubtypes() {
        assertEquals("Л", ScheduleAnalyzer.marker(lecture));
        assertEquals("П", ScheduleAnalyzer.marker(practice));
    }

    @Test
    void analyzerCountsKindsAndTotalNeed() {
        ScheduleAnalyzer a = ScheduleAnalyzer.analyze(List.of(
                "subject;teacher;day;room;durationMin;kind",
                "A;B;C;10;80;лекція",
                "A;B;C;11;80;практика",
                "A;B;C;12;80;практика",
                "A;B;C;13;200;практика"));
        assertEquals(3, a.validCount());
        assertEquals(1, a.count(LessonKind.LECTURE));
        assertEquals(2, a.count(LessonKind.PRACTICE));
        assertEquals(new ResourceNeed(92, 32, 1), a.totalResourceNeed());
        assertEquals(1, a.errors().size());
        assertTrue(a.errors().get(0).startsWith("рядок 5: практика не може тривати"));
    }
}
