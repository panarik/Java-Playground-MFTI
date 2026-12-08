package mfti.lessons.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Семинар, часть 4: пул соединений (как в продакшене).
 *
 * Открытие соединения с базой это дорогая операция: TCP-хендшейк, авторизация,
 * выделение сессии на стороне сервера. У нас база это локальный файл SQLite,
 * где подключение почти бесплатное, поэтому реальную цену подключения
 * имитируем через sleep: CONNECT_COST_MS миллисекунд на каждое открытие
 * соединения. На сетевом PostgreSQL 30-50 ms на новое соединение это норма.
 *
 * Пул (HikariCP, стандарт де-факто, он же внутри Spring Boot) открывает
 * соединения один раз при старте и дальше переиспользует: getConnection()
 * просто берёт готовое из пула.
 *
 * Важно: connection.close() у соединения из пула НЕ закрывает его,
 * а возвращает обратно. Поэтому try-with-resources остаётся обязательным:
 * забыл close -> соединение "утекло", пул скоро опустеет.
 */
public class ConnectionPoolDemo {

    private static final String URL = "jdbc:sqlite:src/main/resources/lesson.db";
    private static final int CONNECT_COST_MS = 50; // имитация цены подключения к сетевой СУБД
    private static final int REQUESTS = 20;

    public static void main(String[] args) throws SQLException {
        createTable();

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(URL);
        config.setMaximumPoolSize(4); // одновременно не больше 4 соединений
        config.setPoolName("seminar-pool");

        // Пул открывает соединения один раз, при старте приложения.
        // Платим цену подключения всего один раз на всё время жизни сервиса.
        System.out.println("Старт пула: открываем соединения заранее (платим "
                + CONNECT_COST_MS + " ms один раз)...");
        sleep(CONNECT_COST_MS);

        try (HikariDataSource dataSource = new HikariDataSource(config)) {
            long start = System.currentTimeMillis();
            for (int i = 0; i < REQUESTS; i++) {
                insertViaPool(dataSource, "Pooled#" + i, i);
            }
            long pooled = System.currentTimeMillis() - start;

            start = System.currentTimeMillis();
            for (int i = 0; i < REQUESTS; i++) {
                insertWithoutPool("Plain#" + i, i);
            }
            long plain = System.currentTimeMillis() - start;

            System.out.printf("%d запросов через пул: %d ms%n", REQUESTS, pooled);
            System.out.printf("%d запросов без пула:  %d ms (каждый раз новое подключение: TCP + авторизация)%n", REQUESTS, plain);

            System.out.println("Соединений в пуле: занято " + dataSource.getHikariPoolMXBean().getActiveConnections()
                    + ", свободно " + dataSource.getHikariPoolMXBean().getIdleConnections()
                    + ", всего " + dataSource.getHikariPoolMXBean().getTotalConnections());
        }
    }

    private static void insertViaPool(HikariDataSource dataSource, String name, int score) {
        // готовое соединение из пула: цену подключения уже заплатили при старте.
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

    private static void insertWithoutPool(String name, int score) {
        // каждый запрос открывает НОВОЕ соединение и платит полную цену подключения
        try (Connection connection = openExpensiveConnection();
             PreparedStatement ps = connection.prepareStatement("insert into students (name, score) values (?, ?)")) {
            ps.setString(1, name);
            ps.setInt(2, score);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Открытие соединения к сетевой СУБД: DNS, TCP-хендшейк, TLS,
     * авторизация, создание сессии на сервере. SQLite это локальный файл,
     * поэтому реальную цену имитируем sleep'ом.
     */
    private static Connection openExpensiveConnection() throws SQLException {
        sleep(CONNECT_COST_MS);
        return DriverManager.getConnection(URL);
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void createTable() throws SQLException {
        try (Connection connection = DriverManager.getConnection(URL);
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
