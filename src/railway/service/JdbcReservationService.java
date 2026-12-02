package railway.service;

import railway.db.BerthDAO;
import railway.db.DatabaseManager;
import railway.db.PassengerDAO;
import railway.db.TicketDAO;
import railway.db.TrainDAO;
import railway.model.BookingStatus;
import railway.model.ConfirmedTicket;
import railway.model.Passenger;
import railway.model.Ticket;
import railway.model.Train;
import railway.model.WaitingListTicket;
import railway.util.PNRGenerator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcReservationService implements ReservationService {

    @Override
    public List<Train> getAllTrains() {
        try (Connection conn = DatabaseManager.getConnection()) {
            return TrainDAO.findAll(conn);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load trains.", e);
        }
    }

    @Override
    public Train getTrain(String trainNumber) {
        if (trainNumber == null) {
            return null;
        }
        try (Connection conn = DatabaseManager.getConnection()) {
            return TrainDAO.findByNumber(conn, trainNumber.trim(), false);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load train " + trainNumber + ".", e);
        }
    }

    @Override
    public List<Train> searchByRoute(String source, String destination) {
        try (Connection conn = DatabaseManager.getConnection()) {
            return TrainDAO.searchByRoute(conn, source, destination);
        } catch (SQLException e) {
            throw new DataAccessException("Could not search trains by route.", e);
        }
    }

    @Override
    public List<Train> searchByKeyword(String keyword) {
        try (Connection conn = DatabaseManager.getConnection()) {
            return TrainDAO.searchByKeyword(conn, keyword);
        } catch (SQLException e) {
            throw new DataAccessException("Could not search trains by keyword.", e);
        }
    }

    @Override
    public Ticket findTicket(String pnr) {
        if (pnr == null) {
            return null;
        }
        try (Connection conn = DatabaseManager.getConnection()) {
            return TicketDAO.findByPnr(conn, pnr.trim(), false);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load ticket " + pnr + ".", e);
        }
    }

    @Override
    public List<Ticket> getAllTickets() {
        try (Connection conn = DatabaseManager.getConnection()) {
            return TicketDAO.findAll(conn);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load booking history.", e);
        }
    }

    @Override
    public OperationResult bookTicket(Train train, List<Passenger> passengers) {
        if (train == null) {
            return OperationResult.fail("Train not found.");
        }
        if (passengers == null || passengers.isEmpty()) {
            return OperationResult.fail("At least one passenger is required.");
        }
        if (passengers.size() > 6) {
            return OperationResult.fail("Maximum 6 passengers per ticket.");
        }
        for (Passenger passenger : passengers) {
            if (passenger.getAge() <= 0 || passenger.getAge() > 120) {
                return OperationResult.fail("Invalid age for passenger " + passenger.getName() + ".");
            }
        }

        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            // Row lock: no other booking or cancellation can change the seat count here.
            Train locked = TrainDAO.findByNumber(conn, train.getTrainNumber(), true);
            if (locked == null) {
                conn.rollback();
                return OperationResult.fail("Train not found.");
            }

            String pnr = PNRGenerator.nextPNR();
            int seatsNeeded = passengers.size();
            Ticket ticket;

            if (locked.getAvailableSeats() >= seatsNeeded) {
                // Ticket row first: berth_allocations and passengers both reference it.
                ticket = new ConfirmedTicket(pnr, locked, passengers);
                TicketDAO.insert(conn, ticket);
                for (Passenger passenger : passengers) {
                    String berth = BerthDAO.allocate(conn, locked.getTrainNumber(), pnr,
                            passenger.getBerthPreference(), locked.getTotalSeats());
                    if (berth == null) {
                        throw new SQLException("Berth allocation failed for PNR " + pnr);
                    }
                    passenger.setAssignedBerth(berth);
                }
                PassengerDAO.insertAll(conn, pnr, passengers);
                TrainDAO.changeAvailableSeats(conn, locked.getTrainNumber(), -seatsNeeded);
                conn.commit();
                return OperationResult.ok("Ticket CONFIRMED. Your PNR is " + pnr + ".", ticket);
            }

            int position = TicketDAO.nextWaitingPosition(conn, locked.getTrainNumber());
            ticket = new WaitingListTicket(pnr, locked, passengers, position);
            TicketDAO.insert(conn, ticket);
            PassengerDAO.insertAll(conn, pnr, passengers);
            conn.commit();
            return OperationResult.ok("No seats available. Added to WAITING LIST at position WL "
                    + position + ". Your PNR is " + pnr + ".", ticket);
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new DataAccessException("Could not complete booking: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    @Override
    public OperationResult cancelTicket(String pnr) {
        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            Ticket ticket = TicketDAO.findByPnr(conn, pnr == null ? "" : pnr.trim(), true);
            if (ticket == null) {
                conn.rollback();
                return OperationResult.fail("No ticket found for PNR " + pnr + ".");
            }
            if (ticket.getStatus() == BookingStatus.CANCELLED) {
                conn.rollback();
                return OperationResult.fail("Ticket " + ticket.getPnr() + " is already cancelled.");
            }

            String trainNo = ticket.getTrain().getTrainNumber();
            TrainDAO.findByNumber(conn, trainNo, true);

            if (ticket instanceof ConfirmedTicket) {
                int released = BerthDAO.deleteByPnr(conn, ticket.getPnr());
                TrainDAO.changeAvailableSeats(conn, trainNo, released);
            }

            TicketDAO.updateStatus(conn, ticket.getPnr(), BookingStatus.CANCELLED);
            TicketDAO.clearWaitingPosition(conn, ticket.getPnr());
            ticket.setStatus(BookingStatus.CANCELLED);

            List<String> promoted = promoteWaitingList(conn, trainNo);
            conn.commit();

            String message = "Ticket " + ticket.getPnr() + " cancelled successfully.";
            if (!promoted.isEmpty()) {
                message += " Auto-promoted to confirmed: " + join(promoted) + ".";
            }
            return OperationResult.ok(message, ticket, promoted);
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new DataAccessException("Could not cancel ticket: " + e.getMessage(), e);
        } finally {
            closeQuietly(conn);
        }
    }

    private List<String> promoteWaitingList(Connection conn, String trainNo) throws SQLException {
        List<String> promoted = new ArrayList<String>();
        while (true) {
            Train train = TrainDAO.findByNumber(conn, trainNo, true);
            if (train == null || train.getAvailableSeats() <= 0) {
                break;
            }
            String nextPnr = TicketDAO.findNextWaitingPnr(conn, trainNo);
            if (nextPnr == null) {
                break;
            }
            Ticket waiting = TicketDAO.findByPnr(conn, nextPnr, false);
            if (waiting == null || waiting.getStatus() == BookingStatus.CANCELLED) {
                break;
            }
            int seatsNeeded = waiting.getPassengers().size();
            if (train.getAvailableSeats() < seatsNeeded) {
                break;
            }

            for (Passenger passenger : waiting.getPassengers()) {
                String berth = BerthDAO.allocate(conn, trainNo, nextPnr,
                        passenger.getBerthPreference(), train.getTotalSeats());
                if (berth == null) {
                    throw new SQLException("Berth allocation failed during promotion");
                }
                passenger.setAssignedBerth(berth);
            }
            TicketDAO.promoteToConfirmed(conn, nextPnr);
            PassengerDAO.updateBerths(conn, nextPnr, waiting.getPassengers());
            TrainDAO.changeAvailableSeats(conn, trainNo, -seatsNeeded);
            promoted.add(nextPnr);
        }
        TicketDAO.renumberWaiting(conn, trainNo);
        return promoted;
    }

    private void rollbackQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // nothing else to do
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.setAutoCommit(true);
        } catch (SQLException ignored) {
            // nothing else to do
        }
        try {
            conn.close();
        } catch (SQLException ignored) {
            // nothing else to do
        }
    }

    private String join(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(values.get(i));
        }
        return sb.toString();
    }
}
