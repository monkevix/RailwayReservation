package railway.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public abstract class Ticket {
    protected static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final String pnr;
    private final Train train;
    private final List<Passenger> passengers;
    private LocalDateTime bookingTime;
    private BookingStatus status;
    private double totalFare;

    protected Ticket(String pnr, Train train, List<Passenger> passengers, BookingStatus status) {
        this.pnr = pnr;
        this.train = train;
        this.passengers = new ArrayList<Passenger>(passengers);
        this.bookingTime = LocalDateTime.now();
        this.status = status;
        this.totalFare = computeFare();
    }

    private double computeFare() {
        double sum = 0.0;
        for (Passenger passenger : passengers) {
            sum += train.getBaseFare() * passenger.getFareMultiplier();
        }
        return Math.round(sum * 100.0) / 100.0;
    }

    protected void appendCommonHeader(StringBuilder sb) {
        sb.append("PNR           : ").append(pnr).append("\n");
        sb.append("Train         : ").append(train.getTrainNumber())
          .append(" - ").append(train.getTrainName()).append("\n");
        sb.append("Route         : ").append(train.getSource())
          .append(" -> ").append(train.getDestination()).append("\n");
        sb.append("Journey       : ").append(train.getDepartureTime())
          .append(" -> ").append(train.getArrivalTime()).append("\n");
        sb.append("Booked At     : ").append(getFormattedBookingTime()).append("\n");
    }

    public abstract String getTicketSummary();

    public String getPnr() {
        return pnr;
    }

    public Train getTrain() {
        return train;
    }

    public List<Passenger> getPassengers() {
        return passengers;
    }

    public LocalDateTime getBookingTime() {
        return bookingTime;
    }

    public void setBookingTime(LocalDateTime bookingTime) {
        this.bookingTime = bookingTime;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public double getTotalFare() {
        return totalFare;
    }

    public String getFormattedBookingTime() {
        return bookingTime.format(DISPLAY_FORMAT);
    }
}
