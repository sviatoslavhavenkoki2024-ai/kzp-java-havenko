package ua.lpnu.kzp;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Позначає поле, яке {@link CsvExporter} записує в CSV.
 * Анотація лише описує метадані; експорт виконує код, що читає її рефлексією.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CsvColumn {
    /** @return назва стовпця в заголовку CSV */
    String value();
}
