package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StorageTest {

    @TempDir
    Path tmp;

    private static final List<LessonRecord> RECORDS = List.of(
            new LessonRecord("Кросплатформні засоби програмування", "Олексів М. В.", "Понеділок", 1, 301),
            new LessonRecord("Бази даних", "Коваль І. П.", "Понеділок", 2, 215),
            new LessonRecord("Алгоритми, структури даних", "Гнатюк Р. В.", "П'ятниця", 8, 305),
            new LessonRecord("Практикум \"Git\"", "Олексів М. В.", "П'ятниця", 5, 214),
            new LessonRecord("Семінар\nз двох рядків", "Ткач О. С.", "Середа", 4, 112));

    /** Довільний клас без зв'язку з розкладом – експортер не залежить від предметної області. */
    static final class Point {
        @CsvColumn("y")
        private final int y;
        @CsvColumn("x")
        private final int x;
        private final String ignored = "не експортується";

        Point(int x, int y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public String toString() {
            return ignored;
        }
    }

    static final class NoColumns {
    }

    // --- Repository<T> ---

    @Test
    void repositoryReturnsImmutableSnapshotAndFinds() {
        Repository<LessonRecord> repo = new Repository<>();
        repo.addAll(RECORDS);
        List<LessonRecord> snapshot = repo.all();
        repo.add(new LessonRecord("Фізика", "Гнатюк Р. В.", "Четвер", 3, 401));
        assertEquals(5, snapshot.size());
        assertEquals(6, repo.size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(RECORDS.get(0)));
        List<LessonRecord> friday = repo.find(r -> r.day().equals("П'ятниця"));
        assertEquals(2, friday.size());
        // Predicate<? super T>: предикат для Object теж підходить.
        assertEquals(6, repo.find((Object o) -> true).size());
        assertThrows(NullPointerException.class, () -> repo.add(null));
    }

    @Test
    void repositoryFindsByCompositeKey() {
        Repository<LessonRecord> repo = new Repository<>();
        repo.addAll(RECORDS);
        repo.add(new LessonRecord("Бази даних", "Інший викладач", "Понеділок", 2, 100));
        LessonRecord.Key key = new LessonRecord.Key("Бази даних", "Понеділок", 2);
        assertEquals(2, repo.find(r -> r.key().equals(key)).size());
    }

    // --- Exporter ---

    @Test
    void exporterWorksWithAnyAnnotatedClass() throws Exception {
        String csv = CsvExporter.toCsv(Point.class, List.of(new Point(1, 2), new Point(3, 4)));
        String nl = System.lineSeparator();
        assertEquals("x,y" + nl + "1,2" + nl + "3,4" + nl, csv);
    }

    @Test
    void headerIsSortedByFieldName() throws Exception {
        assertEquals(List.of("день", "пара", "аудиторія", "предмет", "викладач"),
                CsvExporter.header(LessonRecord.class));
    }

    @Test
    void escapingCommaQuoteNewline() {
        assertEquals("просто", CsvExporter.escape("просто"));
        assertEquals("\"a,b\"", CsvExporter.escape("a,b"));
        assertEquals("\"Практикум \"\"Git\"\"\"", CsvExporter.escape("Практикум \"Git\""));
        assertEquals("\"a\nb\"", CsvExporter.escape("a\nb"));
        assertEquals("", CsvExporter.escape(null));
    }

    @Test
    void classWithoutColumnsIsRejected() {
        DataStorageException e = assertThrows(DataStorageException.class,
                () -> CsvExporter.toCsv(NoColumns.class, List.of()));
        assertTrue(e.getMessage().contains("@CsvColumn"));
    }

    @Test
    void emptyListGivesHeaderOnly() throws Exception {
        Path file = tmp.resolve("empty.csv");
        CsvExporter.write(file, LessonRecord.class, List.of());
        assertEquals(1, Files.readAllLines(file, StandardCharsets.UTF_8).size());
        assertTrue(LessonRecord.readAll(file).isEmpty());
    }

    // --- Parser ---

    @Test
    void parserHandlesQuotesMultilineAndCrlf() throws Exception {
        List<List<String>> rows = CsvParser.parseDocument("a,\"b,c\"\r\n\"x\"\"y\",\"1\n2\"\n");
        assertEquals(List.of(List.of("a", "b,c"), List.of("x\"y", "1\n2")), rows);
        assertTrue(CsvParser.parseDocument("").isEmpty());
        assertEquals(List.of("a", ""), CsvParser.parse("a,"));
    }

    @Test
    void parserRejectsBrokenQuotes() {
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("\"не закрито,1"));
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("\"a\"b,1"));
        assertThrows(DataStorageException.class, () -> CsvParser.parse("a\nb"));
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument(null));
    }

    // --- Round-trip і помилки ---

    @Test
    void roundTripRestoresEqualObjects() throws Exception {
        Path file = tmp.resolve("sub/lessons.csv");
        CsvExporter.write(file, LessonRecord.class, RECORDS);
        String text = Files.readString(file, StandardCharsets.UTF_8);
        // 1 заголовок + 5 записів, один з яких займає два фізичні рядки.
        assertEquals(7, Files.readAllLines(file, StandardCharsets.UTF_8).size());
        assertEquals(6, CsvParser.parseDocument(text).size());
        assertTrue(text.contains("\"Алгоритми, структури даних\""));
        assertEquals(RECORDS, LessonRecord.readAll(file));
    }

    @Test
    void writeTruncatesOldContent() throws Exception {
        Path file = tmp.resolve("t.csv");
        CsvExporter.write(file, LessonRecord.class, RECORDS);
        CsvExporter.write(file, LessonRecord.class, RECORDS.subList(0, 1));
        assertEquals(RECORDS.subList(0, 1), LessonRecord.readAll(file));
    }

    @Test
    void badFieldCountReported() {
        DataStorageException e = assertThrows(DataStorageException.class,
                () -> LessonRecord.fromCsv("Понеділок,1,301,Бази даних"));
        assertTrue(e.getMessage().contains("5 CSV-полів"));
    }

    @Test
    void badNumberKeepsCause() {
        DataStorageException e = assertThrows(DataStorageException.class,
                () -> LessonRecord.fromCsv("Понеділок,перша,301,Бази даних,Коваль"));
        assertInstanceOf(NumberFormatException.class, e.getCause());
    }

    @Test
    void invariantViolationKeepsCause() {
        DataStorageException e = assertThrows(DataStorageException.class,
                () -> LessonRecord.fromCsv("Понеділок,9,301,Бази даних,Коваль"));
        assertInstanceOf(IllegalArgumentException.class, e.getCause());
        assertTrue(e.getMessage().contains("period"));
    }

    @Test
    void brokenLineInFileNamesRecord() throws Exception {
        Path file = tmp.resolve("bad.csv");
        Files.writeString(file, "день,пара,аудиторія,предмет,викладач\nПонеділок,1,301,БД,Коваль\n"
                + "Вівторок,x,1,A,B\n", StandardCharsets.UTF_8);
        DataStorageException e = assertThrows(DataStorageException.class,
                () -> LessonRecord.readAll(file));
        assertTrue(e.getMessage().startsWith("CSV-запис 2:"));
    }

    @Test
    void wrongHeaderAndEmptyFileRejected() throws Exception {
        Path empty = tmp.resolve("empty.csv");
        Files.writeString(empty, "", StandardCharsets.UTF_8);
        assertThrows(DataStorageException.class, () -> LessonRecord.readAll(empty));
        Path wrong = tmp.resolve("wrong.csv");
        Files.writeString(wrong, "a,b,c,d,e\n", StandardCharsets.UTF_8);
        assertTrue(assertThrows(DataStorageException.class, () -> LessonRecord.readAll(wrong))
                .getMessage().contains("заголовок"));
    }

    @Test
    void missingFileKeepsIoCause() {
        DataStorageException e = assertThrows(DataStorageException.class,
                () -> LessonRecord.readAll(tmp.resolve("nope.csv")));
        assertInstanceOf(NoSuchFileException.class, e.getCause());
    }

    @Test
    void writeIntoDirectoryFails() throws Exception {
        Path dir = Files.createDirectory(tmp.resolve("dir"));
        DataStorageException e = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(dir, LessonRecord.class, RECORDS));
        assertTrue(e.getCause() instanceof java.io.IOException);
    }

    @Test
    void recordFromLessonAndStorageSection() throws Exception {
        List<Lesson> lessons = new ArrayList<>();
        lessons.add(new Lecture("Бази даних", "Коваль І. П.", "Понеділок", 215, 80, 2));
        lessons.add(new Lecture("Без пари", "Коваль І. П.", "Понеділок", 215, 80));
        String section = LessonStorage.exportAndVerify(lessons, tmp.resolve("x.csv"));
        assertTrue(section.contains("Записів у сховищі: 1, пропущено без пари: 1"));
        assertTrue(section.contains("Round-trip: так"));
        assertThrows(IllegalArgumentException.class, () -> LessonRecord.of(lessons.get(1)));
        assertEquals(new LessonRecord("Бази даних", "Коваль І. П.", "Понеділок", 2, 215),
                LessonRecord.of(lessons.get(0)));
    }
}
