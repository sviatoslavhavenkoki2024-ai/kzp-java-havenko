package ua.lpnu.kzp;

/**
 * Практичне заняття для підгрупи: кожен студент працює за комп'ютером.
 * Додаткове правило – тривалість не довша за {@value #MAX_DURATION_MIN} хв (дві пари).
 */
public final class Practice extends Lesson {

    /** Студентів у підгрупі. */
    public static final int SUBGROUP_SIZE = 15;
    /** Найбільша тривалість практики, хв. */
    public static final int MAX_DURATION_MIN = 160;

    /**
     * Створює практичне заняття.
     *
     * @param subject предмет
     * @param teacher викладач
     * @param day день
     * @param room аудиторія
     * @param durationMin тривалість, хв (1..160)
     * @throws IllegalArgumentException якщо тривалість більша за 160 хв
     */
    public Practice(String subject, String teacher, String day, int room, int durationMin) {
        this(subject, teacher, day, room, durationMin, NO_PERIOD);
    }

    /**
     * Створює практичне заняття з номером пари.
     *
     * @param subject предмет
     * @param teacher викладач
     * @param day день
     * @param room аудиторія
     * @param durationMin тривалість, хв (1..160)
     * @param period номер пари 1..8 або {@link Lesson#NO_PERIOD}
     */
    public Practice(String subject, String teacher, String day, int room, int durationMin,
            int period) {
        super(subject, teacher, day, room, durationMin, period);
        if (durationMin > MAX_DURATION_MIN) {
            throw new IllegalArgumentException(
                    "практика не може тривати понад " + MAX_DURATION_MIN + " хв: " + durationMin);
        }
    }

    @Override
    public LessonKind kind() {
        return LessonKind.PRACTICE;
    }

    @Override
    public ResourceNeed resourceNeed() {
        // Місце викладача + місце й комп'ютер для кожного студента підгрупи.
        return new ResourceNeed(SUBGROUP_SIZE + 1, SUBGROUP_SIZE + 1, 0);
    }
}
