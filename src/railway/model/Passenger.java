package railway.model;

public abstract class Passenger {
    private final String name;
    private final int age;
    private final Gender gender;
    private final BerthPreference berthPreference;
    private String assignedBerth;

    protected Passenger(String name, int age, Gender gender, BerthPreference berthPreference) {
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.berthPreference = berthPreference;
        this.assignedBerth = null;
    }

    public abstract String getPassengerType();

    public abstract double getFareMultiplier();

    public String getName() {
        return name;
    }

    public int getAge() {
        return age;
    }

    public Gender getGender() {
        return gender;
    }

    public BerthPreference getBerthPreference() {
        return berthPreference;
    }

    public String getAssignedBerth() {
        return assignedBerth;
    }

    public void setAssignedBerth(String assignedBerth) {
        this.assignedBerth = assignedBerth;
    }

    @Override
    public String toString() {
        return String.format("%-22s %3d   %-3s   %-15s %-16s %s",
                name, age, gender.getCode(), getPassengerType(),
                berthPreference.getDisplayName(),
                assignedBerth == null ? "-" : assignedBerth);
    }
}
