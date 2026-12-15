package mfti.lessons.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Семинар, часть 1: Java работает с базой через интерфейсы JDBC.
 *
 * Всё, что мы тут используем (Connection, Statement, PreparedStatement, ResultSet),
 * это интерфейсы из пакета java.sql. В JDK нет ни одной их реализации для конкретной
 * базы. Реализацию даёт драйвер — библиотека sqlite-jdbc в pom.xml.
 *
 * Схема такая:
 *
 *   наш код -> java.sql.* (интерфейсы) -> sqlite-jdbc (реализация) -> файл lesson.db
 *
 * База тут SQLite: вся база это один файл, сервер не нужен. Для семинара удобно,
 * в продакшене вместо неё обычно PostgreSQL, но код на JDBC выглядит так же —
 * меняется только драйвер и URL подключения.
 */
public class JdbcDemo {

    private static final String URL = "jdbc:sqlite:src/main/resources/lesson.db";
    private static final String INSERT = "insert into students (name, score) values (?, ?);";

    public static void main(String[] args) {
        // try-with-resources: connection закроется сам, даже если упадём с ошибкой
        try (Connection connection = DriverManager.getConnection(URL)) {

            //createTable(connection);

            //insert(connection);                       // простой запрос
            //prepareStatementInsert(connection, "Masha", 40); // предкомпилированный запрос
            //delete(connection);
            //update(connection);
            //massCommitIntoDB(connection);             // 1000 вставок с коммитом на каждую
            //massAutoCommitIntoDB(connection);           // 1000 вставок одной транзакцией
            cleanTable(connection);                     // очистить таблицу после всех экспериментов

            read(connection);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void createTable(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("create table if not exists students (id integer primary key autoincrement, name text, score integer);");
        }
    }

    private static void insert(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("insert into students (name, score) values('Vasia', 80);");
        }
    }

    /**
     * Вставка через конкатенацию строк. Выглядит удобно, но это дыра:
     * если name придёт от пользователя, внутрь можно подсунуть свой SQL.
     * Как именно ломается такой запрос, показываем в TransactionDemo
     * (метод sqlInjectionDemo). Здесь просто помним: так делать нельзя,
     * параметры подставляем через PreparedStatement (см. prepareStatementInsert).
     */
    @SuppressWarnings("unused")
    private static void insertExample(Connection connection, String name, int score) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("insert into students (name, score) values('" + name + "', " + score + ");");
        }
    }

    private static void prepareStatementInsert(Connection connection, String name, int score) throws SQLException {
        // запрос компилируется один раз, значения подставляем через ?
        try (PreparedStatement ps = connection.prepareStatement(INSERT)) {
            ps.setString(1, name);
            ps.setInt(2, score);
            ps.executeUpdate();
        }
    }

    private static void read(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("select name, score from students")) {
            while (rs.next()) {
                // колонки можно доставать и по номеру, и по имени
                System.out.printf("Student name: %s, score: %d\n", rs.getString(1), rs.getInt("score"));
            }
        }
    }

    private static void update(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("update students set name = 'Boris' where id = 2;");
        }
    }

    private static void delete(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("delete from students where id = 1;");
        }
    }

    private static void dropTable(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("drop table if exists students;");
        }
    }

    /**
     * Удаляет все строки, таблица остаётся.
     * В SQLite нет TRUNCATE, поэтому просто DELETE без WHERE.
     * Заодно сбрасываем счётчик autoincrement, чтобы id снова начинался с 1.
     */
    private static void cleanTable(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            int deleted = statement.executeUpdate("delete from students;");
            statement.execute("delete from sqlite_sequence where name = 'students';");
            System.out.println("Таблица очищена, удалено строк: " + deleted);
        }
    }

    /**
     * 1000 вставок, каждая коммитится отдельно (autoCommit = true по умолчанию).
     * Медленно: на каждый коммит база пишет на диск.
     */
    private static void massCommitIntoDB(Connection connection) throws SQLException {
        long start = System.currentTimeMillis();
        for (int i = 0; i < 1000; i++) {
            prepareStatementInsert(connection, "Student#" + i, i);
        }
        System.out.println("Commit на каждую вставку: " + (System.currentTimeMillis() - start) + " ms");
    }

    /**
     * Те же 1000 вставок, но одной транзакцией.
     * Быстро: база пишет на диск один раз, в конце.
     */
    private static void massAutoCommitIntoDB(Connection connection) throws SQLException {
        long start = System.currentTimeMillis();
        connection.setAutoCommit(false);
        for (int i = 0; i < 1000; i++) {
            prepareStatementInsert(connection, "Student#" + i, i);
        }
        connection.commit();
        connection.setAutoCommit(true);
        System.out.println("Одна транзакция на 1000 вставок: " + (System.currentTimeMillis() - start) + " ms");
    }

}
