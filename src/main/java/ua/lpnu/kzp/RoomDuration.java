package ua.lpnu.kzp;

/**
 * Незмінна пара «номер аудиторії – тривалість заняття».
 *
 * @param room        номер аудиторії, більший за 0
 * @param durationMin тривалість у хвилинах, більша за 0
 */
public record RoomDuration(int room, int durationMin) {

    /** Компактний конструктор перевіряє ті самі інваріанти, що й {@link Lesson}. */
    public RoomDuration {
        if (room <= 0 || durationMin <= 0) {
            throw new IllegalArgumentException("аудиторія й тривалість мають бути більшими за 0");
        }
    }

    /** @return тривалість у годинах */
    public double hours() {
        return durationMin / 60.0;
    }
}
