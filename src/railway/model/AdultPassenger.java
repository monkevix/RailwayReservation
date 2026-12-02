package railway.model;

public class AdultPassenger extends Passenger {

    public AdultPassenger(String name, int age, Gender gender, BerthPreference berthPreference) {
        super(name, age, gender, berthPreference);
    }

    @Override
    public String getPassengerType() {
        return "Adult";
    }

    @Override
    public double getFareMultiplier() {
        return 1.0;
    }
}
