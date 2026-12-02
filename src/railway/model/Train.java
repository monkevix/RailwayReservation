package railway.model;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import railway.util.BerthLayout;

public class Train {
    private final String trainNumber;
    private final String trainName;
    private final String source;
    private final String destination;
    private final String departureTime;
    private final String arrivalTime;
    private final double baseFare;
    private final int totalSeats;

    private final List<String> allBerths;
    private final Set<String> occupiedBerths;
    private final Deque<String> waitingList;

    public Train(String trainNumber, String trainName, String source, String destination,
                 String departureTime, String arrivalTime, double baseFare, int totalSeats) {
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.source = source;
        this.destination = destination;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.baseFare = baseFare;
        this.totalSeats = totalSeats;
        this.allBerths = new ArrayList<String>();
        this.occupiedBerths = new LinkedHashSet<String>();
        this.waitingList = new ArrayDeque<String>();
        generateBerths();
    }

    public Train(String trainNumber, String trainName, String source, String destination,
                 String departureTime, String arrivalTime, double baseFare, int totalSeats,
                 Collection<String> occupiedBerths, Collection<String> waitingPnrs) {
        this(trainNumber, trainName, source, destination, departureTime, arrivalTime,
                baseFare, totalSeats);
        if (occupiedBerths != null) {
            this.occupiedBerths.addAll(occupiedBerths);
        }
        if (waitingPnrs != null) {
            for (String pnr : waitingPnrs) {
                this.waitingList.addLast(pnr);
            }
        }
    }

    private void generateBerths() {
        allBerths.addAll(BerthLayout.generate(totalSeats));
    }

    public void restoreState(Collection<String> occupied, Collection<String> waiting) {
        this.occupiedBerths.clear();
        this.waitingList.clear();
        if (occupied != null) {
            this.occupiedBerths.addAll(occupied);
        }
        if (waiting != null) {
            for (String pnr : waiting) {
                this.waitingList.addLast(pnr);
            }
        }
    }

    public String allocateBerth(BerthPreference preference) {
        for (String berth : allBerths) {
            if (!occupiedBerths.contains(berth) && matchesPreference(berth, preference)) {
                occupiedBerths.add(berth);
                return berth;
            }
        }
        for (String berth : allBerths) {
            if (!occupiedBerths.contains(berth)) {
                occupiedBerths.add(berth);
                return berth;
            }
        }
        return null;
    }

    private boolean matchesPreference(String berth, BerthPreference preference) {
        return BerthLayout.matches(berth, preference);
    }

    public void releaseBerth(String berth) {
        if (berth != null) {
            occupiedBerths.remove(berth);
        }
    }

    public void enqueueWaiting(String pnr) {
        waitingList.addLast(pnr);
    }

    public String pollWaiting() {
        return waitingList.pollFirst();
    }

    public void enqueueFront(String pnr) {
        Deque<String> rebuilt = new ArrayDeque<String>();
        rebuilt.addLast(pnr);
        while (!waitingList.isEmpty()) {
            rebuilt.addLast(waitingList.pollFirst());
        }
        waitingList.clear();
        waitingList.addAll(rebuilt);
    }

    public void removeFromWaiting(String pnr) {
        Deque<String> rebuilt = new ArrayDeque<String>();
        while (!waitingList.isEmpty()) {
            String current = waitingList.pollFirst();
            if (!current.equals(pnr)) {
                rebuilt.addLast(current);
            }
        }
        waitingList.clear();
        waitingList.addAll(rebuilt);
    }

    public int getAvailableSeats() {
        return totalSeats - occupiedBerths.size();
    }

    public Set<String> getOccupiedBerths() {
        return Collections.unmodifiableSet(occupiedBerths);
    }

    public int getWaitingListSize() {
        return waitingList.size();
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
    }

    public String getDepartureTime() {
        return departureTime;
    }

    public String getArrivalTime() {
        return arrivalTime;
    }

    public double getBaseFare() {
        return baseFare;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    @Override
    public String toString() {
        return trainNumber + " - " + trainName + " (" + source + " -> " + destination + ")";
    }
}
