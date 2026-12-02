package railway.model;

import java.util.List;

public class ConfirmedTicket extends Ticket {

    public ConfirmedTicket(String pnr, Train train, List<Passenger> passengers) {
        super(pnr, train, passengers, BookingStatus.CONFIRMED);
    }

    @Override
    public String getTicketSummary() {
        StringBuilder sb = new StringBuilder();
        appendCommonHeader(sb);
        sb.append("Status        : ").append(getStatus().getDisplayName()).append("\n");
        sb.append("Passengers    :\n");
        for (Passenger passenger : getPassengers()) {
            sb.append("   ").append(passenger.toString()).append("\n");
        }
        sb.append("Total Fare    : Rs. ").append(String.format("%.2f", getTotalFare()));
        return sb.toString();
    }
}
