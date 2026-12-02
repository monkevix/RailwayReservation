package railway.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public final class DatabaseManager {
    private static String driver = "com.mysql.cj.jdbc.Driver";
    private static String url = "";
    private static String user = "root";
    private static String password = "";

    private static final String CREATE_TRAINS =
            "CREATE TABLE IF NOT EXISTS trains ("
            + " train_no VARCHAR(16) PRIMARY KEY,"
            + " train_name VARCHAR(100) NOT NULL,"
            + " source VARCHAR(60) NOT NULL,"
            + " destination VARCHAR(60) NOT NULL,"
            + " departure_time VARCHAR(8) NOT NULL,"
            + " arrival_time VARCHAR(8) NOT NULL,"
            + " base_fare DECIMAL(10,2) NOT NULL,"
            + " total_seats INT NOT NULL,"
            + " available_seats INT NOT NULL CHECK (available_seats >= 0)"
            + ")";

    private static final String CREATE_TICKETS =
            "CREATE TABLE IF NOT EXISTS tickets ("
            + " pnr VARCHAR(20) PRIMARY KEY,"
            + " train_no VARCHAR(16) NOT NULL,"
            + " ticket_type VARCHAR(20) NOT NULL,"
            + " status VARCHAR(20) NOT NULL,"
            + " total_fare DECIMAL(10,2) NOT NULL,"
            + " booking_time TIMESTAMP NOT NULL,"
            + " waiting_position INT,"
            + " FOREIGN KEY (train_no) REFERENCES trains(train_no)"
            + ")";

    private static final String CREATE_PASSENGERS =
            "CREATE TABLE IF NOT EXISTS passengers ("
            + " pnr VARCHAR(20) NOT NULL,"
            + " passenger_index INT NOT NULL,"
            + " name VARCHAR(100) NOT NULL,"
            + " age INT NOT NULL,"
            + " gender CHAR(1) NOT NULL,"
            + " berth_preference VARCHAR(24) NOT NULL,"
            + " passenger_type VARCHAR(24) NOT NULL,"
            + " assigned_berth VARCHAR(10),"
            + " PRIMARY KEY (pnr, passenger_index),"
            + " FOREIGN KEY (pnr) REFERENCES tickets(pnr) ON DELETE CASCADE"
            + ")";

    private static final String CREATE_BERTHS =
            "CREATE TABLE IF NOT EXISTS berth_allocations ("
            + " train_no VARCHAR(16) NOT NULL,"
            + " berth VARCHAR(10) NOT NULL,"
            + " pnr VARCHAR(20) NOT NULL,"
            + " PRIMARY KEY (train_no, berth),"
            + " FOREIGN KEY (train_no) REFERENCES trains(train_no),"
            + " FOREIGN KEY (pnr) REFERENCES tickets(pnr) ON DELETE CASCADE"
            + ")";

    private static final String[][] SEED_TRAINS = {
            {"12951", "Mumbai Rajdhani", "Mumbai Central", "New Delhi", "17:00", "08:32", "2350.00", "48"},
            {"12952", "New Delhi Rajdhani", "New Delhi", "Mumbai Central", "16:55", "08:35", "2350.00", "48"},
            {"12009", "Shatabdi Express", "Chennai Central", "Bengaluru City", "06:00", "11:10", "1270.00", "40"},
            {"12007", "Shatabdi Express", "Bengaluru City", "Chennai Central", "06:00", "10:50", "1270.00", "40"},
            {"12301", "Howrah Rajdhani", "Howrah Jn", "New Delhi", "16:50", "10:00", "2450.00", "56"},
            {"12302", "New Delhi Rajdhani", "New Delhi", "Howrah Jn", "17:00", "09:55", "2450.00", "56"},
            {"12627", "Karnataka Express", "Bengaluru City", "New Delhi", "19:20", "05:30", "1180.00", "64"},
            {"12628", "Karnataka Express", "New Delhi", "Bengaluru City", "20:00", "06:15", "1180.00", "64"},
            {"12925", "Paschim Express", "Mumbai Central", "Amritsar Jn", "11:30", "14:45", "1420.00", "72"},
            {"12926", "Paschim Express", "Amritsar Jn", "Mumbai Central", "12:15", "16:20", "1420.00", "72"}
    };

    private DatabaseManager() {
    }

    public static synchronized void configure(Properties props) {
        driver = props.getProperty("db.driver", driver);
        url = props.getProperty("db.url", url);
        user = props.getProperty("db.user", user);
        password = props.getProperty("db.password", password);
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new SQLException("JDBC driver not found: " + driver, e);
        }
        Connection conn = DriverManager.getConnection(url, user, password);
        conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        return conn;
    }

    public static void initializeSchema() throws SQLException {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(CREATE_TRAINS);
            stmt.executeUpdate(CREATE_TICKETS);
            stmt.executeUpdate(CREATE_PASSENGERS);
            stmt.executeUpdate(CREATE_BERTHS);
        }
    }

    public static void seedTrainsIfEmpty() throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM trains")) {
                    rs.next();
                    if (rs.getInt(1) > 0) {
                        conn.rollback();
                        return;
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO trains (train_no, train_name, source, destination, "
                        + "departure_time, arrival_time, base_fare, total_seats, available_seats) "
                        + "VALUES (?,?,?,?,?,?,?,?,?)")) {
                    for (String[] row : SEED_TRAINS) {
                        ps.setString(1, row[0]);
                        ps.setString(2, row[1]);
                        ps.setString(3, row[2]);
                        ps.setString(4, row[3]);
                        ps.setString(5, row[4]);
                        ps.setString(6, row[5]);
                        ps.setBigDecimal(7, new java.math.BigDecimal(row[6]));
                        int seats = Integer.parseInt(row[7]);
                        ps.setInt(8, seats);
                        ps.setInt(9, seats);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public static String getUrl() {
        return url;
    }
}
