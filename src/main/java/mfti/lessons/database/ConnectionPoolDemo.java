package mfti.lessons.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Семинар, часть 4: пул соединений (как в продакшене).
 *
 * Открытие соединения с базой это дорогая операция: TCP, авторизация,
 * выделение памяти на стороне сервера. Если на каждый запрос открывать
 * новое соединение через DriverManager.getConnection(), сервис упрётся
 * в это задолго до реальной нагрузки.
 *
 * В продакшене соединения создают заранее и переиспользуют. Это и есть пул.
 * Стандарт де-факто в Java — HikariCP (он же внутри Spring Boot по умолчанию).
 *
 * Важно: connection.close() у соединения из пула НЕ закрывает его,
 * а возвращает обратно в пул. Поэтому try-with-resources остаётся обязательным.
 */
public class ConnectionPoolDemo {

    private static final String URL = "jdbc:sqlite:src/main/resources/lesson.db";

    public static void main(String[] args) throws SQLException {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(URL);
        config.setMaximumPoolSize(4); // одновременно не больше 4 соединений
        config.setPoolName("seminar-pool");

        try (HikariDataSource dataSource = new HikariDataSource(config)) {
            createTable(dataSource);

            long start = System.currentTimeMillis();
            for (int i = 0; i < 10; i++) {
                insertAndRead(dataSource, "Pooled#" + i, i);
            }
            System.out.println("10 запросов через пул: " + (System.currentTimeMillis() - start) + " ms");

            // для сравнения: то же самое без пула, новое соединение на каждый запрос
            start = System.currentTimeMillis();
            for (int i = 0; i < 10; i++) {
                insertAndReadWithoutPool("Plain#" + i, i);
            }
            System.out.println("10 запросов без пула:  " + (System.currentTimeMillis() - start) + " ms");

            System.out.println("\nСоединений в пуле: занято " + dataSource.getHikariPoolMXBean().getActiveConnections()
                    + ", свободно " + dataSource.getHikariPoolMXBean().getIdleConnections()
                    + ", всего " + dataSource.getHikariPoolMXBean().getTotalConnections());
        }
    }

    private static void insertAndRead(HikariDataSource dataSource, String name, int score) {
        // close() вернёт соединение в пул, а не закроет его
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement("insert into students (name, score) values (?, ?)")) {
            ps.setString(1, name);
            ps.setInt(2, score);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void insertAndReadWithoutPool(String name, int score) {
        try (Connection connection = java.sql.DriverManager.getConnection(URL);
             PreparedStatement ps = connection.prepareStatement("insert into students (name, score) values (?, ?)")) {
            ps.setString(1, name);
            ps.setInt(2, score);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void createTable(HikariDataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("create table if not exists students (id integer primary key autoincrement, name text, score integer);");
        }
    }

    // Посмотреть, что лежит в таблице после всех демо:
    @SuppressWarnings("unused")
    private static void readAll(HikariDataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("select count(*) from students")) {
            if (rs.next()) {
                System.out.println("Всего студентов в базе: " + rs.getInt(1));
            }
        }
    }

}
