package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;

/**
 * Розбір CSV (роздільник кома, лапки за RFC 4180): поля в лапках можуть містити
 * коми, подвоєні лапки та перенесення рядка.
 */
public final class CsvParser {

    private CsvParser() {
    }

    /**
     * Розбирає один логічний CSV-запис.
     *
     * @param line текст одного запису
     * @return значення полів
     * @throws DataStorageException якщо формат хибний або записів не один
     */
    public static List<String> parse(String line) throws DataStorageException {
        List<List<String>> records = parseDocument(line);
        if (records.size() != 1) {
            throw new DataStorageException("очікується один CSV-запис, отримано " + records.size());
        }
        return records.get(0);
    }

    /**
     * Розбирає CSV-документ. Стан {@code quoted} відрізняє роздільники-дані від
     * роздільників полів і записів. Підтримуються закінчення рядків LF і CRLF.
     *
     * @param text увесь документ
     * @return список записів; порожній текст дає порожній список
     * @throws DataStorageException якщо лапки не закрито або після них є символи
     */
    public static List<List<String>> parseDocument(String text) throws DataStorageException {
        if (text == null) {
            throw new DataStorageException("CSV-документ не може бути null");
        }
        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        boolean quoteClosed = false;
        int line = 1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' && !quoted && !quoteClosed && current.length() == 0) {
                quoted = true;
            } else if (c == '"' && quoted && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                current.append('"');
                i++;
            } else if (c == '"' && quoted) {
                quoted = false;
                quoteClosed = true;
            } else if (c == ',' && !quoted) {
                fields.add(current.toString());
                current.setLength(0);
                quoteClosed = false;
            } else if ((c == '\r' || c == '\n') && !quoted) {
                fields.add(current.toString());
                records.add(List.copyOf(fields));
                fields = new ArrayList<>();
                current.setLength(0);
                quoteClosed = false;
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                line++;
            } else {
                if (quoteClosed) {
                    throw new DataStorageException(
                            "фізичний рядок " + line + ": символ після закритих лапок");
                }
                if (c == '\n') {
                    line++;
                }
                current.append(c);
            }
        }
        if (quoted) {
            throw new DataStorageException("незакриті лапки в CSV");
        }
        if (!fields.isEmpty() || current.length() > 0) {
            fields.add(current.toString());
            records.add(List.copyOf(fields));
        }
        return List.copyOf(records);
    }
}
