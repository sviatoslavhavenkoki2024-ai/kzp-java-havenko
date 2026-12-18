package ua.lpnu.kzp;

/**
 * Перевірюваний виняток рівня збереження даних: файл, формат CSV, відновлення об'єктів.
 * Причина (cause) зберігається, щоб не втратити вихідну помилку.
 */
public class DataStorageException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * @param message опис помилки
     */
    public DataStorageException(String message) {
        super(message);
    }

    /**
     * @param message опис помилки
     * @param cause   першопричина
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
