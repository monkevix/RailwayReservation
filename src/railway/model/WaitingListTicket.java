package railway.model;

import java.util.List;

public class WaitingListTicket extends Ticket {
    private final int position;

    public WaitingListTicket(String pnr, Train train, List<Passenger> passengers, int position) {
        super(pnr, train, passengers, BookingStatus.WAITING_LIST);
        this.position = position;
    }

    public int getPosition() {
        return position;
    }

    @Override
    public String getTicketSummary() {
        StringBuilder sb = new StringBuilder();
        appendCommonHeader(sb);
        sb.append("Status        : Waiting List (WL ")
          .append(position)
          .append(getStatus() == BookingStatus.CANCELLED ? ", Cancelled" : "")
          .append(")\n");
        sb.append("Passengers    :\n");
        for (Passenger passenger : getPassengers()) {
            sb.append("   ").append(passenger.toString()).append("\n");
        }
        sb.append("Fare if confirmed: Rs. ").append(String.format("%.2f", getTotalFare()));
        return sb.toString();
    }
}
