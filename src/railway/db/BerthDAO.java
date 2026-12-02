package railway.db;

import railway.model.BerthPreference;
import railway.util.BerthLayout;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class BerthDAO {
    private BerthDAO() {
    }

    public static List<String> findOccupied(Connection conn, String trainNo) throws SQLException {
        List<String> berths = new ArrayList<String>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT berth FROM berth_allocations WHERE train_no = ?")) {
            ps.setString(1, trainNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    berths.add(rs.getString("berth"));
                }
            }
        }
        return berths;
    }

    public static String allocate(Connection conn, String trainNo, String pnr,
                                BerthPreference preference, int totalSeats) throws SQLException {
        List<String> occupied = findOccupied(conn, trainNo);
        List<String> candidates = BerthLayout.generate(totalSeats);

        for (String berth : candidates) {
            if (!occupied.contains(berth) && BerthLayout.matches(berth, preference)) {
                return reserve(conn, trainNo, pnr, berth);
            }
        }
        for (String berth : candidates) {
            if (!occupied.contains(berth)) {
                return reserve(conn, trainNo, pnr, berth);
            }
        }
        return null;
    }

    private static String reserve(Connection conn, String trainNo, String pnr, String berth)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO berth_allocations (train_no, berth, pnr) VALUES (?,?,?)")) {
            ps.setString(1, trainNo);
            ps.setString(2, berth);
            ps.setString(3, pnr);
            ps.executeUpdate();
        }
        return berth;
    }

    public static int deleteByPnr(Connection conn, String pnr) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM berth_allocations WHERE pnr = ?")) {
            ps.setString(1, pnr);
            return ps.executeUpdate();
        }
    }
}
