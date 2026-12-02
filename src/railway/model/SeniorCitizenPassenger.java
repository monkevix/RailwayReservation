package railway.model;

public class SeniorCitizenPassenger extends Passenger {

    public SeniorCitizenPassenger(String name, int age, Gender gender, BerthPreference berthPreference) {
        super(name, age, gender, berthPreference);
    }

    @Override
    public String getPassengerType() {
        return "Senior Citizen";
    }

    @Override
    public double getFareMultiplier() {
        return 0.7;
    }
}
