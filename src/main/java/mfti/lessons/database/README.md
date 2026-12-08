# Семинар: базы данных в Java

Проект с исходным примером (JDBC + SQLite): https://github.com/panarik/Java-Playground/tree/master/src/main/java/com/github/panarik/javaLesson/lessons/net/databases

Примеры этого семинара лежат в пакете `mfti/lessons/database/`. База для всех примеров — SQLite, вся база это один файл `src/main/resources/lesson.db`, сервер поднимать не нужно.

# План семинара

## 1. Java работает с базой через интерфейсы

Пример: `JdbcDemo.java` (адаптированный `Main.java` из проекта выше).

Ключевая мысль: весь JDBC это интерфейсы из `java.sql` — `Connection`, `Statement`, `PreparedStatement`, `ResultSet`. В JDK нет ни одной реализации под конкретную базу. Реализацию даёт драйвер, у нас это `org.xerial:sqlite-jdbc` в `pom.xml`:

```
наш код -> java.sql.* (интерфейсы) -> sqlite-jdbc (реализация) -> lesson.db
```

Разбираем:
- `DriverManager.getConnection("jdbc:sqlite:...")` — подключение по URL.
- `Statement` против `PreparedStatement` (запрос с `?` компилируется один раз).
- CRUD: `createTable`, `insert`, `read`, `update`, `delete`, `dropTable`.
- Замер `massCommitIntoDB` против `massAutoCommitIntoDB`: 1000 вставок с коммитом на каждую против одной транзакции. Разница во времени на порядки — лучший способ «почувствовать» цену коммита.

## 2. Что будет, если не добавить библиотеку-драйвер

Пример: `NoDriverDemo.java`.

Демонстрация вживую:
1. Закомментировать `org.xerial:sqlite-jdbc` в `pom.xml`.
2. Запустить `NoDriverDemo` — код **компилируется** (интерфейсы есть в JDK), но падает в рантайме:

```
java.sql.SQLException: No suitable driver found for jdbc:sqlite:...
```

3. Вернуть dependency, запустить снова — работает.

Вывод для студентов: интерфейс без реализации — это просто контракт. Тот же контракт реализуют драйверы PostgreSQL, MySQL, Oracle; поменять базу — поменять драйвер и URL, код на JDBC останется тем же.

## 3. Транзакции и SQL-инъекции

Пример: `TransactionDemo.java`.

- Перевод баллов между двумя счетами: два `UPDATE` в одной транзакции. Имитируем сбой посередине — `rollback` откатывает оба, балансы не расходятся.
- SQL-инъекция: ввод `' OR '1'='1` в запрос, собранный конкатенацией, возвращает всех студентов. Тот же ввод через `PreparedStatement` ищется буквально и не находит никого. Отсюда правило: пользовательский ввод — только через `?`.

## 4. Как это выглядит в продакшене

### Пул соединений

Пример: `ConnectionPoolDemo.java`.

Открытие соединения — дорогая операция, в продакшене соединения создают заранее и переиспользуют. Стандарт — HikariCP (он же по умолчанию внутри Spring Boot). Важный нюанс: `connection.close()` у соединения из пула не закрывает его, а возвращает в пул, поэтому try-with-resources обязателен.

Честная оговорка для семинара: на SQLite реальной разницы нет, потому что SQLite это локальный файл и подключение дешёвое. Поэтому в демо цена подключения к сетевой СУБД (TCP + авторизация, ~50 ms) имитируется через `sleep` в `openExpensiveConnection()` — об этом прямо сказано в коде, не выдаём за настоящий замер. На такой имитации видно: пул платит цену подключения один раз при старте, без пула платит каждый запрос. Дополнительно показываем вывод MXBean: сколько соединений в пуле занято и свободно.

### Настоящая СУБД и миграции

В продакшене вместо SQLite обычно PostgreSQL, а код трогает базу не напрямую, а через слои:
- JDBC -> пул (HikariCP) -> при желании ORM (Hibernate) или Spring Data JPA поверх.
- Схему базы (`CREATE TABLE`, `ALTER TABLE`, ...) никто не правит руками на проде. Изменения схемы оформляются **миграциями** — версионируемыми SQL-скриптами (Flyway, Liquibase), которые хранятся в git вместе с кодом.

Живой пример миграций: `src/main/resources/db-demo-2/` — там настоящий `changelog.sql`, скриншоты прогона Liquibase на нашем PostgreSQL (`update`, таблица версий `DATABASECHANGELOG`, откат `rollback-count`) и README, как та же миграция доезжает до базы через Merge Request. Показываем после рассказа про транзакции: от «голого SQL из кода» к «миграция версионируется и откатывается».

### Тулинг: Bytebase

На работе мы используем Bytebase — платформу поверх миграций. Поток такой:
1. Разработчик пишет SQL-миграцию и открывает **Merge Request**.
2. Bytebase подхватывает MR, прогоняет автоматические проверки SQL (lint, рискованные операции типа `DROP` без бэкапа, блокировки таблиц).
3. После ревью и мержа Bytebase сам раскатывает миграцию по окружениям (test -> staging -> prod) и хранит историю: кто, что и когда применил.

То есть на семинаре мы делаем `statement.execute("create table ...")` руками из кода, а в продакшене то же изменение проходит путь «MR -> ревью -> автоматический rollout». Показать на живом примере нашего Bytebase: issues, пайплайн изменения, история по базе.

Если живого доступа нет, показываем по скриншотам из `src/main/resources/db-demo/`:
1. `01-shift-left-diagram.svg` — идея shift-left: проверка SQL переехала из продакшена в пул-реквест.
2. `02-pr-review-comment.png` — бот Bytebase комментирует PR: ошибка `NOT NULL без DEFAULT` блокирует мерж, warning про комментарий к колонке нет.
3. `03-pr-sql-review-warning.png` — те же замечания инлайн во вкладке Files changed.
4. `04-actions-test-auto-prod-approval.png` — пайплайн после мержа: на test раскатилось само, prod ждёт approve.
5. `05-bytebase-release-applied.png` — в Bytebase создан Release с привязкой к коммиту в git.
6. `06-bytebase-prod-applied.png` — изменение применено на prod, вся история на месте.

# Запуск примеров

```bash
# собрать
mvn compile

# пример 1: JDBC + SQLite
mvn exec:java -Dexec.mainClass="mfti.lessons.database.JdbcDemo"

# пример 2: без драйвера (сначала закомментировать sqlite-jdbc в pom.xml)
mvn exec:java -Dexec.mainClass="mfti.lessons.database.NoDriverDemo"

# пример 3: транзакции и инъекции
mvn exec:java -Dexec.mainClass="mfti.lessons.database.TransactionDemo"

# пример 4: пул соединений
mvn exec:java -Dexec.mainClass="mfti.lessons.database.ConnectionPoolDemo"
```
