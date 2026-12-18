package ua.lpnu.kzp;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Універсальний рефлексивний CSV-експортер для будь-якого класу з полями
 * {@link CsvColumn}. Не містить назв предметних класів.
 *
 * <p>Порядок стовпців детермінований: поля сортуються за Java-назвою, бо порядок
 * {@link Class#getDeclaredFields()} специфікацією не гарантується.
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    /**
     * Повертає анотовані поля класу в стабільному порядку з відкритим доступом.
     *
     * @param type клас записів
     * @return відсортовані поля
     * @throws DataStorageException якщо полів немає або до них немає доступу
     */
    public static List<Field> columns(Class<?> type) throws DataStorageException {
        Objects.requireNonNull(type, "type");
        List<Field> fields = Arrays.stream(type.getDeclaredFields())
                .filter(f -> f.isAnnotationPresent(CsvColumn.class))
                .sorted(Comparator.comparing(Field::getName))
                .toList();
        if (fields.isEmpty()) {
            throw new DataStorageException("клас " + type.getSimpleName() + " не має полів @CsvColumn");
        }
        for (Field f : fields) {
            if (!f.trySetAccessible()) {
                throw new DataStorageException("немає доступу до поля " + f.getName());
            }
        }
        return fields;
    }

    /**
     * @param type клас записів
     * @return назви стовпців у порядку експорту
     * @throws DataStorageException якщо клас не має анотованих полів
     */
    public static List<String> header(Class<?> type) throws DataStorageException {
        return columns(type).stream().map(f -> f.getAnnotation(CsvColumn.class).value()).toList();
    }

    /**
     * Формує CSV-текст: заголовок і по одному запису на об'єкт. Тип передається окремо,
     * бо для порожнього списку його неможливо визначити з елементів.
     *
     * @param <T>     тип записів
     * @param type    клас записів
     * @param records записи
     * @return CSV з роздільником рядків поточної ОС
     * @throws DataStorageException якщо поле неможливо прочитати
     */
    public static <T> String toCsv(Class<T> type, List<? extends T> records)
            throws DataStorageException {
        List<Field> fields = columns(type);
        String nl = System.lineSeparator();
        StringBuilder csv = new StringBuilder(header(type).stream()
                .map(CsvExporter::escape).collect(Collectors.joining(","))).append(nl);
        for (T record : records) {
            List<String> values = new ArrayList<>();
            for (Field f : fields) {
                try {
                    values.add(escape(f.get(record)));
                } catch (IllegalAccessException e) {
                    throw new DataStorageException("не вдалося прочитати поле " + f.getName(), e);
                }
            }
            csv.append(String.join(",", values)).append(nl);
        }
        return csv.toString();
    }

    /**
     * Записує CSV у файл UTF-8, створюючи каталоги й перезаписуючи старий вміст.
     *
     * @param <T>     тип записів
     * @param path    шлях до файлу
     * @param type    клас записів
     * @param records записи
     * @throws DataStorageException якщо поле неможливо прочитати або файл записати
     */
    public static <T> void write(Path path, Class<T> type, List<? extends T> records)
            throws DataStorageException {
        String csv = toCsv(type, records);
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, csv, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } catch (IOException e) {
            throw new DataStorageException("не вдалося записати CSV: " + path, e);
        }
    }

    /**
     * Екранує значення: поле з комою, лапкою або перенесенням рядка береться в лапки,
     * а лапки всередині подвоюються.
     *
     * @param value значення поля (null → порожній рядок)
     * @return CSV-подання
     */
    public static String escape(Object value) {
        String text = Objects.toString(value, "");
        boolean quote = text.contains(",") || text.contains("\"")
                || text.contains("\r") || text.contains("\n");
        return quote ? "\"" + text.replace("\"", "\"\"") + "\"" : text;
    }
}
