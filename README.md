# Розклад занять (варіант 3) – лабораторна робота № 5

## Призначення

Програма читає записи розкладу з `data/input.csv`, перевіряє кожен рядок,
обчислює показники варіанта 3 і формує звіт у консоль та у файл `out/report.txt`.
Хибні рядки не зупиняють програму: для кожного виводиться номер рядка й причина.

## Формат входу

UTF-8, один запис у рядку, поля розділені `;`, перший рядок – заголовок.
Шосте поле `kind` (`лекція` або `практика`) і сьоме `period` (номер пари 1..8)
необов'язкові: файли ЛР № 1–2 (`data/input-v1.csv`) і ЛР № 3 (`data/input-v2.csv`)
читаються без змін.

```text
subject;teacher;day;room;durationMin;kind;period
Бази даних;Коваль І. П.;Понеділок;215;80;лекція;2
Комп'ютерні мережі;Ткач О. С.;Середа;112;160;практика;4
```

| Поле | Тип | Правило |
|---|---|---|
| subject | String | не порожнє |
| teacher | String | не порожнє |
| day | String | не порожнє |
| room | int | ціле > 0 |
| durationMin | int | ціле > 0; для практики ≤ 160 |
| kind | LessonKind | `лекція` / `практика`, необов'язкове |
| period | int | 1..8, необов'язкове |

Показники: кількість коректних записів, сумарна тривалість, найменший номер
аудиторії, найдовше заняття.

## Збірка та запуск

```text
mvnw.cmd verify
java -jar target/kzp-schedule-1.4.0.jar --version
java -jar target/kzp-schedule-1.4.0.jar
java -jar target/kzp-schedule-1.4.0.jar --input data/input.csv --output out/report.txt
java -jar target/kzp-schedule-1.4.0.jar --day Середа --room 214 --top 3
java -jar target/kzp-schedule-1.4.0.jar --export out/lessons.csv
java -jar target/kzp-schedule-1.4.0.jar --help
```

На macOS та Ubuntu замість `mvnw.cmd` використовуйте `./mvnw`.
Коди завершення: 0 – успіх, 1 – помилка читання/запису вхідного файла чи звіту, 2 – хибні аргументи, 3 – помилка збереження CSV (`DataStorageException`).

## Модель даних (ЛР № 2)

- `Lesson` – незмінний клас-сутність (`private final` поля, без сеттерів). Конструктор
  перевіряє інваріанти: предмет, викладач і день не `null` і не порожні; аудиторія й
  тривалість більші за 0. `Lesson.fromCsv(line)` розбирає один рядок CSV.
- `RoomDuration` – record «аудиторія – тривалість» з перевіркою в компактному конструкторі.
- `ScheduleAnalyzer` – цикл читання (додає номер рядка до повідомлення), показники, звіт.

Відмінність від ЛР № 1: масив рядків `String[]` і перевірки в аналізаторі замінено
об'єктами `Lesson`; формат CSV і текст звіту не змінилися.

## Ієрархія (ЛР № 3)

```text
Lesson (abstract sealed)  – спільні поля, інваріанти, equals/hashCode, fromCsv
├── Lecture   – resourceNeed(): 60 місць, 1 проєктор
└── Practice  – resourceNeed(): 16 місць і 16 комп'ютерів; тривалість ≤ 160 хв
LessonKind (enum) – LECTURE «лекція», PRACTICE «практика»
ResourceNeed (record) – місця, комп'ютери, проєктори; plus()
```

Звіт містить незмінні показники ЛР № 1–2 і новий розділ «Потреба в ресурсах»,
обчислений поліморфним викликом `lesson.resourceNeed()` без перевірок типу.

## Запити Stream API (ЛР № 4)

Клас `ScheduleQueries` (вхідна колекція не змінюється):

| Запит | Метод | Конвеєр | Результат |
|---|---|---|---|
| filter | `byDay(lessons, day)` | `filter(day)` → `toUnmodifiableList` | `List<Lesson>` |
| map | `subjectNames(lessons)` | `map(subject)` → `distinct` → `sorted` | `List<String>` |
| groupingBy | `countByTeacher(lessons)` | `groupingBy(teacher, TreeMap, counting)` | `Map<String, Long>` |
| статистика | `periodStatistics(lessons)` | `filter(hasPeriod)` → `summarizingInt(period)` | `IntSummaryStatistics` |
| top-N | `topByPeriod(lessons, n)` | `sorted(пара ↓, предмет ↑)` → `limit(n)` | `List<Lesson>` |
| Optional | `findByRoom(lessons, room)` | `filter(room)` → `findFirst` | `Optional<Lesson>` |
| ★ | `countByDayAndTeacher(lessons)` | `groupingBy(day, groupingBy(teacher, counting))` | `Map<String, Map<String, Long>>` |

## Збереження в CSV (ЛР № 5)

- `Repository<T>` – `add`, `all()` (незмінний знімок), `find(Predicate<? super T>)`.
- `@CsvColumn("назва")` – `@Retention(RUNTIME)`, `@Target(FIELD)`.
- `CsvExporter` – рефлексивний експорт будь-якого класу з `@CsvColumn`; стовпці
  відсортовано за Java-назвами полів; екранування `,`, `"`, перенесень рядка; UTF-8.
- `CsvParser` – розбір CSV з полями в лапках, зокрема багаторядковими.
- `LessonRecord` – предмет, викладач, день, пара, аудиторія; ключ – предмет + день + пара.
- `DataStorageException` – перевірюваний виняток зі збереженою причиною.

Програма записує `out/lessons.csv`, читає його назад і перевіряє round-trip:

```text
день,пара,аудиторія,предмет,викладач
Понеділок,1,301,Кросплатформні засоби програмування,Олексів М. В.
П'ятниця,8,305,"Алгоритми, структури даних",Гнатюк Р. В.
П'ятниця,5,214,"Практикум ""Git, CI і Maven""",Олексів М. В.
```
