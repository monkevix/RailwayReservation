package railway.service;

import railway.model.Passenger;
import railway.model.Ticket;
import railway.model.Train;

import java.util.List;

public interface ReservationService {
    List<Train> getAllTrains();

    Train getTrain(String trainNumber);

    List<Train> searchByRoute(String source, String destination);

    List<Train> searchByKeyword(String keyword);

    OperationResult bookTicket(Train train, List<Passenger> passengers);

    OperationResult cancelTicket(String pnr);

    Ticket findTicket(String pnr);

    List<Ticket> getAllTickets();
}
