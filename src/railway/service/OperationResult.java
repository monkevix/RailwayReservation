package railway.service;

import railway.model.Ticket;

import java.util.ArrayList;
import java.util.List;

public class OperationResult {
    private final boolean success;
    private final String message;
    private final Ticket ticket;
    private final List<String> promotedPNRs;

    public OperationResult(boolean success, String message, Ticket ticket, List<String> promotedPNRs) {
        this.success = success;
        this.message = message;
        this.ticket = ticket;
        this.promotedPNRs = promotedPNRs == null
                ? new ArrayList<String>() : new ArrayList<String>(promotedPNRs);
    }

    public static OperationResult ok(String message, Ticket ticket) {
        return new OperationResult(true, message, ticket, null);
    }

    public static OperationResult ok(String message, Ticket ticket, List<String> promoted) {
        return new OperationResult(true, message, ticket, promoted);
    }

    public static OperationResult fail(String message) {
        return new OperationResult(false, message, null, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public List<String> getPromotedPNRs() {
        return promotedPNRs;
    }
}
