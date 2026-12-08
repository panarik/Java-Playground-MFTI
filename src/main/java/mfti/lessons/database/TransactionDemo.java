package mfti.lessons.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Семинар, часть 3: транзакции и SQL-инъекции.
 *
 * Транзакция: перевод баллов от одного студента другому.
 * Два UPDATE должны выполниться вместе или не выполниться вовсе.
 * Если между ними ошибка, делаем rollback, иначе деньги "создадутся из воздуха".
 *
 * SQL-инъекция: почему нельзя собирать запрос конкатенацией строк
 * и нужен PreparedStatement.
 */
public class TransactionDemo {

    private static final String URL = "jdbc:sqlite:src/main/resources/lesson.db";

    public static void main(String[] args) {
        try (Connection connection = DriverManager.getConnection(URL)) {
            prepareAccounts(connection);

            printBalances(connection, "До перевода");
            transfer(connection, "Vasia", "Masha", 50, false); // успешный перевод
            printBalances(connection, "После успешного перевода 50");

            transfer(connection, "Vasia", "Masha", 50, true); // упадём посередине
            printBalances(connection, "После упавшего перевода (балансы не изменились, сработал rollback)");

            sqlInjectionDemo(connection);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Перевод amount от from к to.
     * Если failInTheMiddle = true, "падаем" между двумя UPDATE, имитируя сбой.
     */
    private static void transfer(Connection connection, String from, String to, int amount, boolean failInTheMiddle) throws SQLException {
        String minus = "update accounts set balance = balance - ? where name = ?";
        String plus = "update accounts set balance = balance + ? where name = ?";

        connection.setAutoCommit(false); // начинаем транзакцию
        try (PreparedStatement psMinus = connection.prepareStatement(minus);
             PreparedStatement psPlus = connection.prepareStatement(plus)) {

            psMinus.setInt(1, amount);
            psMinus.setString(2, from);
            psMinus.executeUpdate();

            if (failInTheMiddle) {
                throw new SQLException("Имитация сбоя: сеть отвалилась между двумя UPDATE");
            }

            psPlus.setInt(1, amount);
            psPlus.setString(2, to);
            psPlus.executeUpdate();

            connection.commit(); // оба UPDATE прошли, фиксируем
        } catch (SQLException e) {
            connection.rollback(); // что-то пошло не так, откатываем оба UPDATE
            System.out.println("Перевод отменён: " + e.getMessage());
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private static void sqlInjectionDemo(Connection connection) throws SQLException {
        System.out.println("\n--- SQL-инъекция ---");
        createStudentsIfAbsent(connection);

        // злонамеренный "ввод пользователя"
        String evilInput = "' OR '1'='1";

        // так делать НЕЛЬЗЯ: строка вставляется в запрос как есть
        try (Statement statement = connection.createStatement()) {
            String sql = "select * from students where name = '" + evilInput + "'";
            System.out.println("Опасный запрос:  " + sql);
            ResultSet rs = statement.executeQuery(sql);
            int count = 0;
            while (rs.next()) count++;
            System.out.println("Statement вернул строк: " + count + " (вернулись ВСЕ студенты!)");
        }

        // а так правильно: значение никогда не станет частью SQL
        try (PreparedStatement ps = connection.prepareStatement("select * from students where name = ?")) {
            ps.setString(1, evilInput);
            ResultSet rs = ps.executeQuery();
            int count = 0;
            while (rs.next()) count++;
            System.out.println("PreparedStatement вернул строк: " + count + " (ищет имя буквально)");
        }
    }

    private static void prepareAccounts(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("drop table if exists accounts;");
            statement.execute("create table accounts (name text primary key, balance integer);");
            statement.executeUpdate("insert into accounts values ('Vasia', 100), ('Masha', 100);");
        }
    }

    private static void createStudentsIfAbsent(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("create table if not exists students (id integer primary key autoincrement, name text, score integer);");
            ResultSet rs = statement.executeQuery("select count(*) from students");
            if (rs.next() && rs.getInt(1) == 0) {
                statement.executeUpdate("insert into students (name, score) values ('Vasia', 80), ('Masha', 40);");
            }
        }
    }

    private static void printBalances(Connection connection, String title) throws SQLException {
        System.out.println("\n" + title + ":");
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("select name, balance from accounts")) {
            while (rs.next()) {
                System.out.printf("  %s: %d\n", rs.getString("name"), rs.getInt("balance"));
            }
        }
    }

}
