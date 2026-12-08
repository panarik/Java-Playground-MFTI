package mfti.lessons.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Семинар, часть 2: что будет, если не добавить драйвер в проект.
 *
 * Этот класс ничего не импортирует из драйвера, только интерфейсы java.sql.
 * Он скомпилируется всегда, даже если убрать sqlite-jdbc из pom.xml:
 * интерфейсы есть в самой JDK.
 *
 * Но в рантайме DriverManager ищет реализацию, которая умеет открыть
 * наш URL "jdbc:sqlite:...". Без библиотеки sqlite-jdbc такой реализации
 * в classpath нет, и мы получаем:
 *
 *   java.sql.SQLException: No suitable driver found for jdbc:sqlite:...
 *
 * Демонстрация на семинаре:
 *   1. Закомментировать dependency org.xerial:sqlite-jdbc в pom.xml.
 *   2. Запустить этот класс. Код компилируется, но падает в рантайме.
 *   3. Вернуть dependency, запустить снова: всё работает.
 *
 * Вывод: JDBC это контракт (интерфейсы), а драйвер это его реализация.
 * Контракт один и тот же для SQLite, PostgreSQL, MySQL — реализации разные.
 */
public class NoDriverDemo {

    private static final String URL = "jdbc:sqlite:src/main/resources/lesson.db";

    public static void main(String[] args) {
        System.out.println("Подключаемся к: " + URL);
        try (Connection connection = DriverManager.getConnection(URL)) {
            System.out.println("Подключились. Реализация Connection: " + connection.getClass().getName());
        } catch (SQLException e) {
            // без драйвера попадаем сюда: "No suitable driver found for jdbc:sqlite:..."
            System.out.println("Поймали " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

}
