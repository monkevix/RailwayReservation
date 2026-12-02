package railway.service;

import railway.model.BookingStatus;
import railway.model.ConfirmedTicket;
import railway.model.Passenger;
import railway.model.Ticket;
import railway.model.Train;
import railway.model.WaitingListTicket;
import railway.util.PNRGenerator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InMemoryReservationService implements ReservationService {
    private final Map<String, Train> trains = new LinkedHashMap<String, Train>();
    private final Map<String, Ticket> ticketsByPNR = new LinkedHashMap<String, Ticket>();

    public InMemoryReservationService() {
        seedTrains();
    }

    private void seedTrains() {
        addTrain(new Train("12951", "Mumbai Rajdhani", "Mumbai Central", "New Delhi",
                "17:00", "08:32", 2350.0, 48));
        addTrain(new Train("12952", "New Delhi Rajdhani", "New Delhi", "Mumbai Central",
                "16:55", "08:35", 2350.0, 48));
        addTrain(new Train("12009", "Shatabdi Express", "Chennai Central", "Bengaluru City",
                "06:00", "11:10", 1270.0, 40));
        addTrain(new Train("12007", "Shatabdi Express", "Bengaluru City", "Chennai Central",
                "06:00", "10:50", 1270.0, 40));
        addTrain(new Train("12301", "Howrah Rajdhani", "Howrah Jn", "New Delhi",
                "16:50", "10:00", 2450.0, 56));
        addTrain(new Train("12302", "New Delhi Rajdhani", "New Delhi", "Howrah Jn",
                "17:00", "09:55", 2450.0, 56));
        addTrain(new Train("12627", "Karnataka Express", "Bengaluru City", "New Delhi",
                "19:20", "05:30", 1180.0, 64));
        addTrain(new Train("12628", "Karnataka Express", "New Delhi", "Bengaluru City",
                "20:00", "06:15", 1180.0, 64));
        addTrain(new Train("12925", "Paschim Express", "Mumbai Central", "Amritsar Jn",
                "11:30", "14:45", 1420.0, 72));
        addTrain(new Train("12926", "Paschim Express", "Amritsar Jn", "Mumbai Central",
                "12:15", "16:20", 1420.0, 72));
    }

    public void addTrain(Train train) {
        trains.put(train.getTrainNumber(), train);
    }

    public List<Train> getAllTrains() {
        return new ArrayList<Train>(trains.values());
    }

    public Train getTrain(String trainNumber) {
        if (trainNumber == null) {
            return null;
        }
        return trains.get(trainNumber.trim());
    }

    public List<Train> searchByRoute(String source, String destination) {
        List<Train> result = new ArrayList<Train>();
        for (Train train : trains.values()) {
            if (same(train.getSource(), source) && same(train.getDestination(), destination)) {
                result.add(train);
            }
        }
        Collections.sort(result, new Comparator<Train>() {
            @Override
            public int compare(Train a, Train b) {
                return a.getDepartureTime().compareTo(b.getDepartureTime());
            }
        });
        return result;
    }

    public List<Train> searchByKeyword(String keyword) {
        String query = keyword == null ? "" : keyword.trim().toLowerCase();
        List<Train> result = new ArrayList<Train>();
        for (Train train : trains.values()) {
            if (train.getTrainNumber().toLowerCase().contains(query)
                    || train.getTrainName().toLowerCase().contains(query)
                    || train.getSource().toLowerCase().contains(query)
                    || train.getDestination().toLowerCase().contains(query)) {
                result.add(train);
            }
        }
        return result;
    }

    private boolean same(String actual, String query) {
        return actual != null && query != null && actual.equalsIgnoreCase(query.trim());
    }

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

        String pnr = PNRGenerator.nextPNR();
        int seatsNeeded = passengers.size();

        if (train.getAvailableSeats() >= seatsNeeded) {
            ConfirmedTicket ticket = new ConfirmedTicket(pnr, train, passengers);
            for (Passenger passenger : ticket.getPassengers()) {
                passenger.setAssignedBerth(train.allocateBerth(passenger.getBerthPreference()));
            }
            ticketsByPNR.put(pnr, ticket);
            return OperationResult.ok("Ticket CONFIRMED. Your PNR is " + pnr + ".", ticket);
        }

        int position = train.getWaitingListSize() + 1;
        WaitingListTicket ticket = new WaitingListTicket(pnr, train, passengers, position);
        train.enqueueWaiting(pnr);
        ticketsByPNR.put(pnr, ticket);
        return OperationResult.ok("No seats available. Added to WAITING LIST at position WL "
                + position + ". Your PNR is " + pnr + ".", ticket);
    }

    public OperationResult cancelTicket(String pnr) {
        Ticket ticket = findTicket(pnr);
        if (ticket == null) {
            return OperationResult.fail("No ticket found for PNR " + pnr + ".");
        }
        if (ticket.getStatus() == BookingStatus.CANCELLED) {
            return OperationResult.fail("Ticket " + ticket.getPnr() + " is already cancelled.");
        }

        Train train = ticket.getTrain();
        if (ticket instanceof ConfirmedTicket) {
            for (Passenger passenger : ticket.getPassengers()) {
                if (passenger.getAssignedBerth() != null) {
                    train.releaseBerth(passenger.getAssignedBerth());
                    passenger.setAssignedBerth(null);
                }
            }
        } else {
            train.removeFromWaiting(ticket.getPnr());
        }
        ticket.setStatus(BookingStatus.CANCELLED);

        List<String> promoted = promoteWaitingList(train);
        String message = "Ticket " + ticket.getPnr() + " cancelled successfully.";
        if (!promoted.isEmpty()) {
            message += " Auto-promoted to confirmed: " + join(promoted) + ".";
        }
        return OperationResult.ok(message, ticket, promoted);
    }

    private List<String> promoteWaitingList(Train train) {
        List<String> promoted = new ArrayList<String>();
        while (train.getAvailableSeats() > 0) {
            String pnr = train.pollWaiting();
            if (pnr == null) {
                break;
            }
            Ticket waiting = ticketsByPNR.get(pnr);
            if (waiting == null || waiting.getStatus() == BookingStatus.CANCELLED) {
                continue;
            }
            int seatsNeeded = waiting.getPassengers().size();
            if (train.getAvailableSeats() < seatsNeeded) {
                train.enqueueFront(pnr);
                break;
            }
            ConfirmedTicket confirmed = new ConfirmedTicket(pnr, train, waiting.getPassengers());
            for (Passenger passenger : confirmed.getPassengers()) {
                passenger.setAssignedBerth(train.allocateBerth(passenger.getBerthPreference()));
            }
            ticketsByPNR.put(pnr, confirmed);
            promoted.add(pnr);
        }
        return promoted;
    }

    public Ticket findTicket(String pnr) {
        if (pnr == null) {
            return null;
        }
        return ticketsByPNR.get(pnr.trim());
    }

    public List<Ticket> getAllTickets() {
        List<Ticket> result = new ArrayList<Ticket>(ticketsByPNR.values());
        Collections.sort(result, new Comparator<Ticket>() {
            @Override
            public int compare(Ticket a, Ticket b) {
                return b.getBookingTime().compareTo(a.getBookingTime());
            }
        });
        return result;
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
