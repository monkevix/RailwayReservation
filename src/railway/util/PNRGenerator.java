package railway.util;

import java.util.concurrent.atomic.AtomicInteger;

public final class PNRGenerator {
    private static final AtomicInteger COUNTER = new AtomicInteger(240000000);

    private PNRGenerator() {
    }

    public static String nextPNR() {
        return String.valueOf(COUNTER.incrementAndGet());
    }
}
