package railway.db;

import railway.model.BookingStatus;
import railway.model.ConfirmedTicket;
import railway.model.Passenger;
import railway.model.Ticket;
import railway.model.Train;
import railway.model.WaitingListTicket;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public final class TicketDAO {
    private TicketDAO() {
    }

    public static Ticket findByPnr(Connection conn, String pnr, boolean forUpdate)
            throws SQLException {
        String sql = "SELECT pnr, train_no, ticket_type, status, booking_time, "
                + "waiting_position FROM tickets WHERE pnr = ?"
                + (forUpdate ? " FOR UPDATE" : "");
        String trainNo;
        String type;
        BookingStatus status;
        java.time.LocalDateTime bookedAt;
        int position;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pnr);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                trainNo = rs.getString("train_no");
                type = rs.getString("ticket_type");
                status = BookingStatus.valueOf(rs.getString("status"));
                bookedAt = rs.getTimestamp("booking_time").toLocalDateTime();
                position = rs.getInt("waiting_position");
            }
        }

        Train train = TrainDAO.findByNumber(conn, trainNo, false);
        List<Passenger> passengers = PassengerDAO.findByPnr(conn, pnr);
        Ticket ticket;
        if ("CONFIRMED".equals(type)) {
            ticket = new ConfirmedTicket(pnr, train, passengers);
        } else {
            ticket = new WaitingListTicket(pnr, train, passengers, position);
        }
        ticket.setStatus(status);
        ticket.setBookingTime(bookedAt);
        return ticket;
    }

    public static List<Ticket> findAll(Connection conn) throws SQLException {
        List<String> pnrs = new ArrayList<String>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT pnr FROM tickets ORDER BY booking_time DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                pnrs.add(rs.getString("pnr"));
            }
        }
        List<Ticket> tickets = new ArrayList<Ticket>();
        for (String pnr : pnrs) {
            Ticket ticket = findByPnr(conn, pnr, false);
            if (ticket != null) {
                tickets.add(ticket);
            }
        }
        return tickets;
    }

    public static void insert(Connection conn, Ticket ticket) throws SQLException {
        String type = ticket instanceof ConfirmedTicket ? "CONFIRMED" : "WAITING_LIST";
        Integer position = ticket instanceof WaitingListTicket
                ? ((WaitingListTicket) ticket).getPosition() : null;
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO tickets (pnr, train_no, ticket_type, status, total_fare, "
                + "booking_time, waiting_position) VALUES (?,?,?,?,?,?,?)")) {
            ps.setString(1, ticket.getPnr());
            ps.setString(2, ticket.getTrain().getTrainNumber());
            ps.setString(3, type);
            ps.setString(4, ticket.getStatus().name());
            ps.setBigDecimal(5, java.math.BigDecimal.valueOf(ticket.getTotalFare()));
            ps.setTimestamp(6, Timestamp.valueOf(ticket.getBookingTime()));
            if (position == null) {
                ps.setNull(7, java.sql.Types.INTEGER);
            } else {
                ps.setInt(7, position.intValue());
            }
            ps.executeUpdate();
        }
    }

    public static int nextWaitingPosition(Connection conn, String trainNo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COALESCE(MAX(waiting_position), 0) + 1 FROM tickets "
                + "WHERE train_no = ? AND status = 'WAITING_LIST'")) {
            ps.setString(1, trainNo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public static String findNextWaitingPnr(Connection conn, String trainNo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT pnr FROM tickets WHERE train_no = ? AND status = 'WAITING_LIST' "
                + "ORDER BY waiting_position, pnr LIMIT 1 FOR UPDATE")) {
            ps.setString(1, trainNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("pnr") : null;
            }
        }
    }

    public static void updateStatus(Connection conn, String pnr, BookingStatus status)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE tickets SET status = ? WHERE pnr = ?")) {
            ps.setString(1, status.name());
            ps.setString(2, pnr);
            ps.executeUpdate();
        }
    }

    public static void clearWaitingPosition(Connection conn, String pnr) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE tickets SET waiting_position = NULL WHERE pnr = ?")) {
            ps.setString(1, pnr);
            ps.executeUpdate();
        }
    }

    public static void promoteToConfirmed(Connection conn, String pnr) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE tickets SET ticket_type = 'CONFIRMED', status = 'CONFIRMED', "
                + "waiting_position = NULL WHERE pnr = ?")) {
            ps.setString(1, pnr);
            ps.executeUpdate();
        }
    }

    public static void renumberWaiting(Connection conn, String trainNo) throws SQLException {
        List<String> pnrs = new ArrayList<String>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT pnr FROM tickets WHERE train_no = ? AND status = 'WAITING_LIST' "
                + "ORDER BY waiting_position, pnr")) {
            ps.setString(1, trainNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pnrs.add(rs.getString("pnr"));
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE tickets SET waiting_position = ? WHERE pnr = ?")) {
            for (int i = 0; i < pnrs.size(); i++) {
                ps.setInt(1, i + 1);
                ps.setString(2, pnrs.get(i));
                ps.addBatch();
            }
            if (!pnrs.isEmpty()) {
                ps.executeBatch();
            }
        }
    }


}
