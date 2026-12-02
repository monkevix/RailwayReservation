package railway.db;

import railway.model.AdultPassenger;
import railway.model.BerthPreference;
import railway.model.ChildPassenger;
import railway.model.Gender;
import railway.model.Passenger;
import railway.model.SeniorCitizenPassenger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class PassengerDAO {
    private PassengerDAO() {
    }

    public static void insertAll(Connection conn, String pnr, List<Passenger> passengers)
            throws SQLException {
        String sql = "INSERT INTO passengers (pnr, passenger_index, name, age, gender, "
                + "berth_preference, passenger_type, assigned_berth) VALUES (?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < passengers.size(); i++) {
                Passenger passenger = passengers.get(i);
                ps.setString(1, pnr);
                ps.setInt(2, i);
                ps.setString(3, passenger.getName());
                ps.setInt(4, passenger.getAge());
                ps.setString(5, passenger.getGender().getCode());
                ps.setString(6, passenger.getBerthPreference().name());
                ps.setString(7, typeCode(passenger));
                ps.setString(8, passenger.getAssignedBerth());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public static List<Passenger> findByPnr(Connection conn, String pnr) throws SQLException {
        List<Passenger> passengers = new ArrayList<Passenger>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT passenger_index, name, age, gender, berth_preference, passenger_type, "
                + "assigned_berth FROM passengers WHERE pnr = ? ORDER BY passenger_index")) {
            ps.setString(1, pnr);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("name");
                    int age = rs.getInt("age");
                    Gender gender = genderFromCode(rs.getString("gender"));
                    BerthPreference preference = BerthPreference.valueOf(
                            rs.getString("berth_preference"));
                    Passenger passenger = create(name, age, gender, preference,
                            rs.getString("passenger_type"));
                    passenger.setAssignedBerth(rs.getString("assigned_berth"));
                    passengers.add(passenger);
                }
            }
        }
        return passengers;
    }

    public static void updateBerths(Connection conn, String pnr, List<Passenger> passengers)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE passengers SET assigned_berth = ? WHERE pnr = ? AND passenger_index = ?")) {
            for (int i = 0; i < passengers.size(); i++) {
                ps.setString(1, passengers.get(i).getAssignedBerth());
                ps.setString(2, pnr);
                ps.setInt(3, i);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static Passenger create(String name, int age, Gender gender,
                                    BerthPreference preference, String type) {
        if ("CHILD".equals(type)) {
            return new ChildPassenger(name, age, gender, preference);
        }
        if ("SENIOR".equals(type)) {
            return new SeniorCitizenPassenger(name, age, gender, preference);
        }
        return new AdultPassenger(name, age, gender, preference);
    }

    private static String typeCode(Passenger passenger) {
        if (passenger instanceof ChildPassenger) {
            return "CHILD";
        }
        if (passenger instanceof SeniorCitizenPassenger) {
            return "SENIOR";
        }
        return "ADULT";
    }

    private static Gender genderFromCode(String code) {
        if ("F".equals(code)) {
            return Gender.FEMALE;
        }
        if ("O".equals(code)) {
            return Gender.OTHER;
        }
        return Gender.MALE;
    }
}
