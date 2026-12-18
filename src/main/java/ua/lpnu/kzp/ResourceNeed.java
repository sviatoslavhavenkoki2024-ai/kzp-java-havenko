package ua.lpnu.kzp;

/**
 * Потреба заняття в ресурсах аудиторії.
 *
 * @param seats     кількість місць
 * @param computers кількість робочих місць із комп'ютером
 * @param projectors кількість проєкторів
 */
public record ResourceNeed(int seats, int computers, int projectors) {

    /** Нульова потреба – нейтральний елемент для підсумовування. */
    public static final ResourceNeed NONE = new ResourceNeed(0, 0, 0);

    /** Значення не можуть бути від'ємними. */
    public ResourceNeed {
        if (seats < 0 || computers < 0 || projectors < 0) {
            throw new IllegalArgumentException("потреба в ресурсах не може бути від'ємною");
        }
    }

    /**
     * @param other інша потреба
     * @return сума двох потреб
     */
    public ResourceNeed plus(ResourceNeed other) {
        return new ResourceNeed(seats + other.seats, computers + other.computers,
                projectors + other.projectors);
    }
}
