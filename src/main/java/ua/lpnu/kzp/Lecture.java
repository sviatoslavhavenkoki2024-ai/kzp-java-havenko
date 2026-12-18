package ua.lpnu.kzp;

/** Лекція: проводиться для потоку, потребує великої кількості місць і проєктора. */
public final class Lecture extends Lesson {

    /** Місць для лекційного потоку. */
    public static final int STREAM_SEATS = 60;

    /**
     * Створює лекцію; інваріанти перевіряє базовий клас.
     *
     * @param subject предмет
     * @param teacher викладач
     * @param day день
     * @param room аудиторія
     * @param durationMin тривалість, хв
     */
    public Lecture(String subject, String teacher, String day, int room, int durationMin) {
        super(subject, teacher, day, room, durationMin);
    }

    @Override
    public LessonKind kind() {
        return LessonKind.LECTURE;
    }

    @Override
    public ResourceNeed resourceNeed() {
        return new ResourceNeed(STREAM_SEATS, 0, 1);
    }
}
