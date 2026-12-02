package railway.model;

public class ChildPassenger extends Passenger {

    public ChildPassenger(String name, int age, Gender gender, BerthPreference berthPreference) {
        super(name, age, gender, berthPreference);
    }

    @Override
    public String getPassengerType() {
        return "Child";
    }

    @Override
    public double getFareMultiplier() {
        return 0.5;
    }
}
