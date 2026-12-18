package ua.lpnu.kzp;

import java.util.Locale;

/** Вид заняття – фіксована множина значень шостого поля CSV. */
public enum LessonKind {
    /** Лекція для потоку. */
    LECTURE("лекція"),
    /** Практичне (лабораторне) заняття для підгрупи. */
    PRACTICE("практика");

    private final String label;

    LessonKind(String label) {
        this.label = label;
    }

    /** @return українська назва для CSV і звіту */
    public String label() {
        return label;
    }

    /**
     * Розпізнає вид за українською назвою або іменем константи (без урахування регістру).
     *
     * @param text значення поля kind
     * @return вид заняття
     * @throws IllegalArgumentException якщо значення невідоме
     */
    public static LessonKind parse(String text) {
        String t = text.strip().toLowerCase(Locale.ROOT);
        for (LessonKind k : values()) {
            if (k.label.equals(t) || k.name().toLowerCase(Locale.ROOT).equals(t)) {
                return k;
            }
        }
        throw new IllegalArgumentException("невідомий вид заняття: '" + text.strip() + "'");
    }
}
