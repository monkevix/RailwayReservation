package railway.util;

import railway.model.BerthPreference;

import java.util.ArrayList;
import java.util.List;

public final class BerthLayout {
    private static final String[] SUFFIXES = {"L", "M", "U", "L", "M", "U", "SL", "SU"};

    private BerthLayout() {
    }

    public static List<String> generate(int totalSeats) {
        List<String> berths = new ArrayList<String>();
        for (int i = 0; i < totalSeats; i++) {
            berths.add((i + 1) + SUFFIXES[i % SUFFIXES.length]);
        }
        return berths;
    }

    public static boolean matches(String berth, BerthPreference preference) {
        if (preference == BerthPreference.NO_PREFERENCE) {
            return true;
        }
        String suffix = berth.replaceAll("\\d", "");
        switch (preference) {
            case LOWER:      return suffix.equals("L");
            case MIDDLE:     return suffix.equals("M");
            case UPPER:      return suffix.equals("U");
            case SIDE_LOWER: return suffix.equals("SL");
            case SIDE_UPPER: return suffix.equals("SU");
            default:         return true;
        }
    }
}
