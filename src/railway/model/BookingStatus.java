package railway.model;

public enum BookingStatus {
    CONFIRMED("Confirmed"),
    WAITING_LIST("Waiting List"),
    CANCELLED("Cancelled");

    private final String displayName;

    BookingStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
