package railway.db;

import railway.model.Train;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TrainDAO {
    private static final String COLUMNS =
            " train_no, train_name, source, destination, departure_time, arrival_time, "
            + "base_fare, total_seats";

    private TrainDAO() {
    }

    public static List<Train> findAll(Connection conn) throws SQLException {
        return query(conn, "SELECT" + COLUMNS + " FROM trains ORDER BY train_no");
    }

    public static Train findByNumber(Connection conn, String trainNo, boolean forUpdate)
            throws SQLException {
        String sql = "SELECT" + COLUMNS + " FROM trains WHERE train_no = ?"
                + (forUpdate ? " FOR UPDATE" : "");
        List<Train> found = query(conn, sql, trainNo);
        return found.isEmpty() ? null : found.get(0);
    }

    public static List<Train> searchByRoute(Connection conn, String source, String destination)
            throws SQLException {
        return query(conn, "SELECT" + COLUMNS
                        + " FROM trains WHERE LOWER(source) = LOWER(?) AND LOWER(destination) = LOWER(?)"
                        + " ORDER BY departure_time",
                source, destination);
    }

    public static List<Train> searchByKeyword(Connection conn, String keyword) throws SQLException {
        String like = "%" + keyword.toLowerCase() + "%";
        return query(conn, "SELECT" + COLUMNS + " FROM trains WHERE "
                        + "LOWER(train_no) LIKE ? OR LOWER(train_name) LIKE ? "
                        + "OR LOWER(source) LIKE ? OR LOWER(destination) LIKE ?"
                        + " ORDER BY train_no",
                like, like, like, like);
    }

    public static void changeAvailableSeats(Connection conn, String trainNo, int delta)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE trains SET available_seats = available_seats + ? WHERE train_no = ?")) {
            ps.setInt(1, delta);
            ps.setString(2, trainNo);
            ps.executeUpdate();
        }
    }

    private static List<Train> query(Connection conn, String sql, Object... params)
            throws SQLException {
        List<Train> trains = new ArrayList<Train>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    trains.add(new Train(
                            rs.getString("train_no"),
                            rs.getString("train_name"),
                            rs.getString("source"),
                            rs.getString("destination"),
                            rs.getString("departure_time"),
                            rs.getString("arrival_time"),
                            rs.getBigDecimal("base_fare").doubleValue(),
                            rs.getInt("total_seats")));
                }
            }
        }
        decorate(conn, trains);
        return trains;
    }

    private static void decorate(Connection conn, List<Train> trains) throws SQLException {
        if (trains.isEmpty()) {
            return;
        }
        Map<String, List<String>> occupied = new HashMap<String, List<String>>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT train_no, berth FROM berth_allocations")) {
            while (rs.next()) {
                String no = rs.getString("train_no");
                if (!occupied.containsKey(no)) {
                    occupied.put(no, new ArrayList<String>());
                }
                occupied.get(no).add(rs.getString("berth"));
            }
        }

        Map<String, List<String>> waiting = new HashMap<String, List<String>>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT train_no, pnr FROM tickets WHERE status = 'WAITING_LIST' "
                     + "ORDER BY waiting_position, pnr")) {
            while (rs.next()) {
                String no = rs.getString("train_no");
                if (!waiting.containsKey(no)) {
                    waiting.put(no, new ArrayList<String>());
                }
                waiting.get(no).add(rs.getString("pnr"));
            }
        }

        for (Train train : trains) {
            List<String> berths = occupied.get(train.getTrainNumber());
            List<String> pnrs = waiting.get(train.getTrainNumber());
            train.restoreState(berths, pnrs);
        }
    }
}
