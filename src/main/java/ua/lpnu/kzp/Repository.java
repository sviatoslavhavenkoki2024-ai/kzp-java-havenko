package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Узагальнене сховище записів у пам'яті.
 *
 * @param <T> тип записів
 */
public final class Repository<T> {

    private final List<T> items = new ArrayList<>();

    /**
     * Додає запис.
     *
     * @param item запис, не {@code null}
     * @throws NullPointerException якщо запис {@code null}
     */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "item"));
    }

    /**
     * Додає всі записи.
     *
     * @param newItems записи, без {@code null}
     */
    public void addAll(List<? extends T> newItems) {
        newItems.forEach(this::add);
    }

    /** @return незмінний знімок усіх записів у порядку додавання */
    public List<T> all() {
        return List.copyOf(items);
    }

    /**
     * Повертає записи, що задовольняють умову.
     *
     * @param condition предикат для T або його надтипу
     * @return незмінний список знайдених записів
     */
    public List<T> find(Predicate<? super T> condition) {
        Objects.requireNonNull(condition, "condition");
        return items.stream().filter(condition).toList();
    }

    /** @return кількість записів */
    public int size() {
        return items.size();
    }
}
