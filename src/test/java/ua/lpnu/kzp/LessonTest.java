package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LessonTest {

    @Test
    void constructorAcceptsValidValues() {
        // Arrange + Act
        Lesson l = new Lecture("Бази даних", "Коваль І. П.", "Вівторок", 215, 80);
        // Assert
        assertEquals("Бази даних", l.subject());
        assertEquals("Коваль І. П.", l.teacher());
        assertEquals("Вівторок", l.day());
        assertEquals(215, l.room());
        assertEquals(80, l.durationMin());
    }

    @Test
    void constructorAcceptsBoundaryOne() {
        Lesson l = new Lecture("A", "B", "C", 1, 1);
        assertEquals(1, l.room());
        assertEquals(1, l.durationMin());
    }

    @Test
    void constructorRejectsNull() {
        assertThrows(NullPointerException.class, () -> new Lecture(null, "T", "D", 1, 1));
        assertThrows(NullPointerException.class, () -> new Lecture("S", null, "D", 1, 1));
        assertThrows(NullPointerException.class, () -> new Lecture("S", "T", null, 1, 1));
    }

    @Test
    void constructorRejectsBlankText() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new Lecture("S", "  ", "D", 1, 1));
        assertEquals("порожнє поле teacher", e.getMessage());
    }

    @Test
    void constructorRejectsZeroAndNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Lecture("S", "T", "D", 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new Lecture("S", "T", "D", 10, 0));
        assertThrows(IllegalArgumentException.class, () -> new Lecture("S", "T", "D", -5, 10));
        assertThrows(IllegalArgumentException.class, () -> new Lecture("S", "T", "D", 10, -40));
    }

    @Test
    void fromCsvParsesValidLine() {
        Lesson l = Lesson.fromCsv("Комп'ютерні мережі; Ткач О. С. ;Середа;112;160");
        assertEquals("Ткач О. С.", l.teacher());
        assertEquals(112, l.room());
        assertEquals(160, l.durationMin());
    }

    @Test
    void fromCsvRejectsWrongFieldCount() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Lesson.fromCsv("Філософія;Бондар Т. М.;Середа;120"));
        assertEquals("очікувалось 5 полів, отримано 4", e.getMessage());
    }

    @Test
    void fromCsvRejectsBadNumber() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Lesson.fromCsv("Фізика;Гнатюк Р. В.;П'ятниця;abc;80"));
        assertTrue(e.getMessage().contains("room"));
        assertTrue(e.getCause() instanceof NumberFormatException);
    }

    @Test
    void fromCsvRejectsInvariantViolation() {
        assertThrows(IllegalArgumentException.class,
                () -> Lesson.fromCsv("Англійська мова;Мельник Л. А.;Понеділок;508;-40"));
    }

    @Test
    void toStringUsesReportFormat() {
        Lesson l = new Lecture("Бази даних", "Коваль І. П.", "Вівторок", 215, 80);
        assertEquals("Бази даних (Коваль І. П., Вівторок, ауд. 215) - 80 хв", l.toString());
    }

    @Test
    void recordHasValueEqualityAndAccessors() {
        RoomDuration a = new RoomDuration(112, 90);
        RoomDuration b = new Lecture("S", "T", "D", 112, 90).roomDuration();
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, new RoomDuration(112, 80));
        assertEquals(112, a.room());
        assertEquals(1.5, a.hours(), 1e-9);
        assertEquals("RoomDuration[room=112, durationMin=90]", a.toString());
    }

    @Test
    void recordRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new RoomDuration(0, 10));
        assertThrows(IllegalArgumentException.class, () -> new RoomDuration(10, -1));
    }
}
