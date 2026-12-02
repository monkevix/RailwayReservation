package railway.ui;

import railway.model.BerthPreference;
import railway.model.BookingStatus;
import railway.model.Gender;
import railway.model.Passenger;
import railway.model.AdultPassenger;
import railway.model.ChildPassenger;
import railway.model.SeniorCitizenPassenger;
import railway.model.Ticket;
import railway.model.Train;
import railway.service.InMemoryReservationService;
import railway.service.OperationResult;
import railway.service.ReservationService;
import railway.util.ConsoleInput;

import java.util.ArrayList;
import java.util.List;

public class RailwayReservationUI {
    private final ReservationService service;

    public RailwayReservationUI() {
        this(new InMemoryReservationService());
    }

    public RailwayReservationUI(ReservationService service) {
        this.service = service;
    }

    public void start() {
        printBanner();
        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = ConsoleInput.readInt("Enter your choice: ");
            switch (choice) {
                case 1:
                    searchTrainsMenu();
                    break;
                case 2:
                    showAllTrains();
                    pause();
                    break;
                case 3:
                    checkAvailability();
                    break;
                case 4:
                    bookTicket();
                    break;
                case 5:
                    cancelTicket();
                    break;
                case 6:
                    viewTicketByPNR();
                    break;
                case 7:
                    viewBookingHistory();
                    break;
                case 0:
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
        System.out.println("\nSession ended. Goodbye!");
    }

    private void printBanner() {
        System.out.println();
        System.out.println(line(74));
        System.out.println("        RAILWAY RESERVATION SYSTEM  -  Java Console Edition");
        System.out.println(line(74));
    }

    private void printMainMenu() {
        System.out.println();
        System.out.println("  MAIN MENU");
        System.out.println("  1. Search trains");
        System.out.println("  2. View all trains");
        System.out.println("  3. Check seat availability");
        System.out.println("  4. Book a ticket");
        System.out.println("  5. Cancel a ticket");
        System.out.println("  6. View ticket by PNR");
        System.out.println("  7. View booking history");
        System.out.println("  0. Exit");
        System.out.println();
    }

    private void searchTrainsMenu() {
        System.out.println();
        System.out.println("  SEARCH TRAINS");
        System.out.println("  1. By source and destination");
        System.out.println("  2. By name / number / station keyword");
        int choice = ConsoleInput.readInt("  Choose: ");

        List<Train> results;
        if (choice == 1) {
            String source = ConsoleInput.readLine("  Source station      : ");
            String destination = ConsoleInput.readLine("  Destination station : ");
            results = service.searchByRoute(source, destination);
        } else if (choice == 2) {
            String keyword = ConsoleInput.readLine("  Keyword             : ");
            results = service.searchByKeyword(keyword);
        } else {
            System.out.println("  Invalid choice.");
            pause();
            return;
        }

        if (results.isEmpty()) {
            System.out.println("\n  No trains matched your search.");
        } else {
            System.out.println("\n  " + results.size() + " train(s) found.");
            printTrainTable(results);
        }
        pause();
    }

    private void showAllTrains() {
        System.out.println();
        System.out.println("  ALL TRAINS");
        printTrainTable(service.getAllTrains());
    }

    private void checkAvailability() {
        System.out.println();
        System.out.println("  SEAT AVAILABILITY");
        Train train = selectTrain();
        if (train == null) {
            return;
        }
        System.out.println();
        System.out.println("  Train        : " + train.getTrainNumber() + " - " + train.getTrainName());
        System.out.println("  Route        : " + train.getSource() + " -> " + train.getDestination());
        System.out.println("  Total seats  : " + train.getTotalSeats());
        System.out.println("  Available    : " + train.getAvailableSeats());
        System.out.println("  Booked       : " + (train.getTotalSeats() - train.getAvailableSeats()));
        System.out.println("  Waiting list : " + train.getWaitingListSize());
        System.out.println("  Base fare    : Rs. " + String.format("%.2f", train.getBaseFare()));
        pause();
    }

    private void bookTicket() {
        System.out.println();
        System.out.println("  BOOK A TICKET");
        Train train = selectTrain();
        if (train == null) {
            return;
        }

        System.out.println("\n  Available seats on " + train.getTrainNumber()
                + " : " + train.getAvailableSeats());
        int count = ConsoleInput.readInt("  Number of passengers (1-6): ");
        while (count < 1 || count > 6) {
            count = ConsoleInput.readInt("  Enter a value between 1 and 6: ");
        }

        List<Passenger> passengers = new ArrayList<Passenger>();
        for (int i = 1; i <= count; i++) {
            passengers.add(readPassenger(i));
        }

        System.out.println("\n  --- PASSENGER SUMMARY ---");
        printPassengerHeader();
        for (Passenger passenger : passengers) {
            System.out.println(passenger);
        }

        String confirm = ConsoleInput.readLine("\n  Confirm booking? (y/n): ");
        if (!isYes(confirm)) {
            System.out.println("  Booking not submitted.");
            pause();
            return;
        }

        OperationResult result = service.bookTicket(train, passengers);
        System.out.println("\n  " + (result.isSuccess() ? "SUCCESS: " : "FAILED: ")
                + result.getMessage());
        if (result.getTicket() != null) {
            System.out.println("\n  --- TICKET ---");
            System.out.println(result.getTicket().getTicketSummary());
        }
        pause();
    }

    private Passenger readPassenger(int index) {
        System.out.println("\n  Passenger " + index);

        String name = ConsoleInput.readLine("    Name : ");
        while (name.isEmpty()) {
            name = ConsoleInput.readLine("    Name cannot be empty. Name : ");
        }

        int age = ConsoleInput.readInt("    Age  : ");
        while (age <= 0 || age > 120) {
            age = ConsoleInput.readInt("    Enter age between 1 and 120 : ");
        }

        System.out.println("    Gender : 1-Male  2-Female  3-Other");
        int genderChoice = ConsoleInput.readInt("    Choose: ");
        Gender gender = Gender.MALE;
        if (genderChoice == 2) {
            gender = Gender.FEMALE;
        } else if (genderChoice == 3) {
            gender = Gender.OTHER;
        }

        System.out.println("    Berth  : 1-Lower 2-Middle 3-Upper 4-Side Lower 5-Side Upper 6-Any");
        int berthChoice = ConsoleInput.readInt("    Choose: ");
        BerthPreference preference = berthFromChoice(berthChoice);

        if (age < 12) {
            return new ChildPassenger(name, age, gender, preference);
        }
        if (age >= 60) {
            return new SeniorCitizenPassenger(name, age, gender, preference);
        }
        return new AdultPassenger(name, age, gender, preference);
    }

    private BerthPreference berthFromChoice(int choice) {
        switch (choice) {
            case 1: return BerthPreference.LOWER;
            case 2: return BerthPreference.MIDDLE;
            case 3: return BerthPreference.UPPER;
            case 4: return BerthPreference.SIDE_LOWER;
            case 5: return BerthPreference.SIDE_UPPER;
            default: return BerthPreference.NO_PREFERENCE;
        }
    }

    private void cancelTicket() {
        System.out.println();
        System.out.println("  CANCEL A TICKET");
        String pnr = ConsoleInput.readLine("  Enter PNR: ");
        Ticket ticket = service.findTicket(pnr);
        if (ticket == null) {
            System.out.println("  No ticket found for PNR " + pnr + ".");
            pause();
            return;
        }

        System.out.println("\n  --- TICKET FOUND ---");
        System.out.println(ticket.getTicketSummary());

        if (ticket.getStatus() == BookingStatus.CANCELLED) {
            System.out.println("\n  This ticket is already cancelled.");
            pause();
            return;
        }

        String confirm = ConsoleInput.readLine("\n  Confirm cancellation? (y/n): ");
        if (!isYes(confirm)) {
            System.out.println("  Cancellation not submitted.");
            pause();
            return;
        }

        OperationResult result = service.cancelTicket(pnr);
        System.out.println("\n  " + (result.isSuccess() ? "SUCCESS: " : "FAILED: ")
                + result.getMessage());
        pause();
    }

    private void viewTicketByPNR() {
        System.out.println();
        System.out.println("  VIEW TICKET BY PNR");
        String pnr = ConsoleInput.readLine("  Enter PNR: ");
        Ticket ticket = service.findTicket(pnr);
        if (ticket == null) {
            System.out.println("  No ticket found for PNR " + pnr + ".");
        } else {
            System.out.println("\n  --- TICKET DETAILS ---");
            System.out.println(ticket.getTicketSummary());
        }
        pause();
    }

    private void viewBookingHistory() {
        System.out.println();
        System.out.println("  BOOKING HISTORY");
        List<Ticket> tickets = service.getAllTickets();
        if (tickets.isEmpty()) {
            System.out.println("  No bookings made yet.");
            pause();
            return;
        }

        System.out.printf("  %-12s %-8s %-22s %-14s %5s   %10s   %s%n",
                "PNR", "Train", "Route", "Status", "Pax", "Fare", "Booked At");
        System.out.println("  " + line(100));
        for (Ticket ticket : tickets) {
            System.out.printf("  %-12s %-8s %-22s %-14s %5d   %10.2f   %s%n",
                    ticket.getPnr(),
                    ticket.getTrain().getTrainNumber(),
                    truncate(ticket.getTrain().getSource() + "->" + ticket.getTrain().getDestination(), 22),
                    ticket.getStatus().getDisplayName(),
                    ticket.getPassengers().size(),
                    ticket.getTotalFare(),
                    ticket.getFormattedBookingTime());
        }

        String pnr = ConsoleInput.readLine("\n  Enter a PNR for full details (or 0 to go back): ");
        if (!"0".equals(pnr)) {
            Ticket ticket = service.findTicket(pnr);
            if (ticket == null) {
                System.out.println("  No ticket found for PNR " + pnr + ".");
            } else {
                System.out.println("\n  --- TICKET DETAILS ---");
                System.out.println(ticket.getTicketSummary());
            }
        }
        pause();
    }

    private Train selectTrain() {
        showAllTrains();
        String number = ConsoleInput.readLine("\n  Enter train number (or 0 to go back): ");
        if ("0".equals(number)) {
            return null;
        }
        Train train = service.getTrain(number);
        if (train == null) {
            System.out.println("  No train found with number '" + number + "'.");
            pause();
            return null;
        }
        return train;
    }

    private void printTrainTable(List<Train> trains) {
        System.out.println();
        System.out.printf("  %-8s %-26s %-18s %-18s %-7s %-7s %-10s %s%n",
                "No.", "Train", "From", "To", "Dep", "Arr", "Avail", "WL");
        System.out.println("  " + line(104));
        for (Train train : trains) {
            System.out.printf("  %-8s %-26s %-18s %-18s %-7s %-7s %-10s %d%n",
                    train.getTrainNumber(),
                    truncate(train.getTrainName(), 26),
                    truncate(train.getSource(), 18),
                    truncate(train.getDestination(), 18),
                    train.getDepartureTime(),
                    train.getArrivalTime(),
                    train.getAvailableSeats() + "/" + train.getTotalSeats(),
                    train.getWaitingListSize());
        }
    }

    private void printPassengerHeader() {
        System.out.printf("  %-22s %3s   %-3s   %-15s %-16s %s%n",
                "Name", "Age", "Sex", "Type", "Preference", "Berth");
        System.out.println("  " + line(88));
    }

    private boolean isYes(String value) {
        return "y".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value);
    }

    private String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength - 1) + ".";
    }

    private String line(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append('-');
        }
        return sb.toString();
    }

    private void pause() {
        ConsoleInput.readLine("\n  Press Enter to continue...");
    }
}
