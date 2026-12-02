package railway.model;

public enum BerthPreference {
    LOWER("Lower"),
    MIDDLE("Middle"),
    UPPER("Upper"),
    SIDE_LOWER("Side Lower"),
    SIDE_UPPER("Side Upper"),
    NO_PREFERENCE("Any / No Preference");

    private final String displayName;

    BerthPreference(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
