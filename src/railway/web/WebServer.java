package railway.web;

import railway.model.BerthPreference;
import railway.model.Gender;
import railway.model.Passenger;
import railway.model.AdultPassenger;
import railway.model.ChildPassenger;
import railway.model.SeniorCitizenPassenger;
import railway.model.Ticket;
import railway.model.Train;
import railway.service.DataAccessException;
import railway.service.OperationResult;
import railway.service.ReservationService;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public class WebServer {

    private final ReservationService service;
    private final int port;
    private final File webRoot;
    private HttpServer server;
    private ExecutorService executor;

    public WebServer(ReservationService service, int port) {
        this(service, port, new File("web"));
    }

    public WebServer(ReservationService service, int port, File webRoot) {
        this.service = service;
        this.port = port;
        this.webRoot = webRoot;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", new ApiHandler());
        server.createContext("/", new StaticHandler());

        executor = Executors.newFixedThreadPool(8, new ThreadFactory() {
            private final AtomicInteger counter = new AtomicInteger(1);

            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "web-worker-" + counter.getAndIncrement());
                t.setDaemon(true);
                return t;
            }
        });
        server.setExecutor(executor);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    private void sendJson(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        Headers headers = ex.getResponseHeaders();
        headers.set("Content-Type", "application/json; charset=utf-8");
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendText(HttpExchange ex, int status, String body, String contentType) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        Headers headers = ex.getResponseHeaders();
        headers.set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String readBody(HttpExchange ex) throws IOException {
        byte[] bytes = ex.getRequestBody().readAllBytes();
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> result = new LinkedHashMap<String, String>();
        if (query == null || query.isEmpty()) {
            return result;
        }
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = urlDecode(parts[0]);
            String value = parts.length > 1 ? urlDecode(parts[1]) : "";
            result.put(key, value);
        }
        return result;
    }

    private String urlDecode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return value;
        }
    }

    private String pathSegment(HttpExchange ex, int index) {
        String path = ex.getRequestURI().getPath();
        String[] parts = path.split("/");
        // parts[0] is empty because path starts with /
        if (index + 1 < parts.length) {
            return urlDecode(parts[index + 1]);
        }
        return null;
    }

    private String trainJson(Train train) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"trainNumber\":").append(Json.escape(train.getTrainNumber())).append(",");
        sb.append("\"trainName\":").append(Json.escape(train.getTrainName())).append(",");
        sb.append("\"source\":").append(Json.escape(train.getSource())).append(",");
        sb.append("\"destination\":").append(Json.escape(train.getDestination())).append(",");
        sb.append("\"departureTime\":").append(Json.escape(train.getDepartureTime())).append(",");
        sb.append("\"arrivalTime\":").append(Json.escape(train.getArrivalTime())).append(",");
        sb.append("\"baseFare\":").append(train.getBaseFare()).append(",");
        sb.append("\"totalSeats\":").append(train.getTotalSeats()).append(",");
        sb.append("\"availableSeats\":").append(train.getAvailableSeats()).append(",");
        sb.append("\"waitingListSize\":").append(train.getWaitingListSize());
        sb.append("}");
        return sb.toString();
    }

    private String passengerJson(Passenger p) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"name\":").append(Json.escape(p.getName())).append(",");
        sb.append("\"age\":").append(p.getAge()).append(",");
        sb.append("\"gender\":").append(Json.escape(p.getGender().getCode())).append(",");
        sb.append("\"type\":").append(Json.escape(p.getPassengerType())).append(",");
        sb.append("\"preference\":").append(Json.escape(p.getBerthPreference().getDisplayName())).append(",");
        sb.append("\"berth\":").append(Json.escape(p.getAssignedBerth())).append(",");
        sb.append("\"fareMultiplier\":").append(p.getFareMultiplier());
        sb.append("}");
        return sb.toString();
    }

    private String ticketJson(Ticket ticket) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"pnr\":").append(Json.escape(ticket.getPnr())).append(",");
        sb.append("\"train\":").append(trainJson(ticket.getTrain())).append(",");
        sb.append("\"status\":").append(Json.escape(ticket.getStatus().name())).append(",");
        sb.append("\"statusDisplay\":").append(Json.escape(ticket.getStatus().getDisplayName())).append(",");
        sb.append("\"passengers\":[");
        List<Passenger> passengers = ticket.getPassengers();
        for (int i = 0; i < passengers.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(passengerJson(passengers.get(i)));
        }
        sb.append("],");
        sb.append("\"totalFare\":").append(ticket.getTotalFare()).append(",");
        sb.append("\"bookingTime\":").append(Json.escape(ticket.getFormattedBookingTime()));
        if (ticket instanceof railway.model.WaitingListTicket) {
            sb.append(",\"waitingPosition\":")
                    .append(((railway.model.WaitingListTicket) ticket).getPosition());
        } else {
            sb.append(",\"waitingPosition\":null");
        }
        sb.append("}");
        return sb.toString();
    }

    private BerthPreference berthFromChoice(int choice) {
        switch (choice) {
            case 1:
                return BerthPreference.LOWER;
            case 2:
                return BerthPreference.MIDDLE;
            case 3:
                return BerthPreference.UPPER;
            case 4:
                return BerthPreference.SIDE_LOWER;
            case 5:
                return BerthPreference.SIDE_UPPER;
            default:
                return BerthPreference.NO_PREFERENCE;
        }
    }

    private Gender genderFromCode(String code) {
        if (code == null) {
            return Gender.MALE;
        }
        String v = code.trim().toUpperCase();
        if (v.equals("F") || v.equals("2") || v.equals("FEMALE")) {
            return Gender.FEMALE;
        }
        if (v.equals("O") || v.equals("3") || v.equals("OTHER")) {
            return Gender.OTHER;
        }
        return Gender.MALE;
    }

    private class ApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            String method = ex.getRequestMethod();
            if ("OPTIONS".equalsIgnoreCase(method)) {
                Headers h = ex.getResponseHeaders();
                h.set("Access-Control-Allow-Origin", "*");
                h.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
                h.set("Access-Control-Allow-Headers", "Content-Type");
                ex.sendResponseHeaders(204, -1);
                return;
            }

            String path = ex.getRequestURI().getPath();
            try {
                if (path.equals("/api/trains")) {
                    handleTrains(ex, method);
                } else if (path.startsWith("/api/trains/")) {
                    handleTrain(ex, method);
                } else if (path.equals("/api/tickets")) {
                    handleTickets(ex, method);
                } else if (path.startsWith("/api/tickets/")) {
                    handleTicket(ex, method);
                } else if (path.equals("/api/book")) {
                    handleBook(ex, method);
                } else if (path.equals("/api/cancel")) {
                    handleCancel(ex, method);
                } else {
                    sendJson(ex, 404, "{\"success\":false,\"message\":\"Not found.\"}");
                }
            } catch (DataAccessException e) {
                sendJson(ex, 500, "{\"success\":false,\"message\":" + Json.escape(e.getMessage()) + "}");
            } catch (Exception e) {
                sendJson(ex, 500, "{\"success\":false,\"message\":" + Json.escape(String.valueOf(e.getMessage())) + "}");
            }
        }

        private void handleTrains(HttpExchange ex, String method) throws IOException {
            if (!"GET".equalsIgnoreCase(method)) {
                sendJson(ex, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }
            Map<String, String> q = parseQuery(ex.getRequestURI().getQuery());
            List<Train> trains;
            String source = q.get("source");
            String destination = q.get("destination");
            String keyword = q.get("keyword");
            if (source != null && destination != null && !source.isEmpty() && !destination.isEmpty()) {
                trains = service.searchByRoute(source, destination);
            } else if (keyword != null && !keyword.isEmpty()) {
                trains = service.searchByKeyword(keyword);
            } else {
                trains = service.getAllTrains();
            }
            StringBuilder sb = new StringBuilder();
            sb.append("[");
            for (int i = 0; i < trains.size(); i++) {
                if (i > 0) {
                    sb.append(",");
                }
                sb.append(trainJson(trains.get(i)));
            }
            sb.append("]");
            sendJson(ex, 200, sb.toString());
        }

        private void handleTrain(HttpExchange ex, String method) throws IOException {
            if (!"GET".equalsIgnoreCase(method)) {
                sendJson(ex, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }
            String number = pathSegment(ex, 2);
            Train train = service.getTrain(number);
            if (train == null) {
                sendJson(ex, 404, "{\"success\":false,\"message\":\"Train not found.\"}");
                return;
            }
            sendJson(ex, 200, trainJson(train));
        }

        private void handleTickets(HttpExchange ex, String method) throws IOException {
            if (!"GET".equalsIgnoreCase(method)) {
                sendJson(ex, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }
            List<Ticket> tickets = service.getAllTickets();
            StringBuilder sb = new StringBuilder();
            sb.append("[");
            for (int i = 0; i < tickets.size(); i++) {
                if (i > 0) {
                    sb.append(",");
                }
                sb.append(ticketJson(tickets.get(i)));
            }
            sb.append("]");
            sendJson(ex, 200, sb.toString());
        }

        private void handleTicket(HttpExchange ex, String method) throws IOException {
            if (!"GET".equalsIgnoreCase(method)) {
                sendJson(ex, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }
            String pnr = pathSegment(ex, 2);
            Ticket ticket = service.findTicket(pnr);
            if (ticket == null) {
                sendJson(ex, 404, "{\"success\":false,\"message\":\"Ticket not found.\"}");
                return;
            }
            sendJson(ex, 200, ticketJson(ticket));
        }

        private void handleBook(HttpExchange ex, String method) throws IOException {
            if (!"POST".equalsIgnoreCase(method)) {
                sendJson(ex, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }
            String body = readBody(ex);
            Object parsed = Json.parse(body);
            Map<String, Object> obj = Json.asObject(parsed);
            String trainNumber = Json.str(obj.get("trainNumber"));
            Train train = service.getTrain(trainNumber);
            if (train == null) {
                sendJson(ex, 400, "{\"success\":false,\"message\":\"Train not found.\"}");
                return;
            }

            List<Object> passengerArr = Json.asArray(obj.get("passengers"));
            if (passengerArr.isEmpty()) {
                sendJson(ex, 400, "{\"success\":false,\"message\":\"At least one passenger is required.\"}");
                return;
            }
            List<Passenger> passengers = new ArrayList<Passenger>();
            for (Object po : passengerArr) {
                Map<String, Object> p = Json.asObject(po);
                String name = Json.str(p.get("name"));
                if (name == null || name.trim().isEmpty()) {
                    sendJson(ex, 400, "{\"success\":false,\"message\":\"Passenger name is required.\"}");
                    return;
                }
                int age;
                Object ageObj = p.get("age");
                if (ageObj instanceof Number) {
                    age = ((Number) ageObj).intValue();
                } else {
                    age = Integer.parseInt(String.valueOf(ageObj));
                }
                String genderCode = Json.str(p.get("gender"));
                Gender gender = genderFromCode(genderCode);
                int berthChoice = 6;
                Object berthObj = p.get("berth");
                if (berthObj instanceof Number) {
                    berthChoice = ((Number) berthObj).intValue();
                } else if (berthObj != null) {
                    try {
                        berthChoice = Integer.parseInt(String.valueOf(berthObj));
                    } catch (NumberFormatException ignored) {
                    }
                }
                BerthPreference pref = berthFromChoice(berthChoice);

                Passenger passenger;
                if (age < 12) {
                    passenger = new ChildPassenger(name.trim(), age, gender, pref);
                } else if (age >= 60) {
                    passenger = new SeniorCitizenPassenger(name.trim(), age, gender, pref);
                } else {
                    passenger = new AdultPassenger(name.trim(), age, gender, pref);
                }
                passengers.add(passenger);
            }

            OperationResult result = service.bookTicket(train, passengers);
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append("\"success\":").append(result.isSuccess()).append(",");
            sb.append("\"message\":").append(Json.escape(result.getMessage())).append(",");
            if (result.getTicket() != null) {
                sb.append("\"ticket\":").append(ticketJson(result.getTicket())).append(",");
            } else {
                sb.append("\"ticket\":null,");
            }
            sb.append("\"promotedPNRs\":[");
            List<String> promoted = result.getPromotedPNRs();
            for (int i = 0; i < promoted.size(); i++) {
                if (i > 0) {
                    sb.append(",");
                }
                sb.append(Json.escape(promoted.get(i)));
            }
            sb.append("]");
            sb.append("}");
            sendJson(ex, result.isSuccess() ? 200 : 400, sb.toString());
        }

        private void handleCancel(HttpExchange ex, String method) throws IOException {
            if (!"POST".equalsIgnoreCase(method)) {
                sendJson(ex, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }
            String body = readBody(ex);
            Object parsed = Json.parse(body);
            Map<String, Object> obj = Json.asObject(parsed);
            String pnr = Json.str(obj.get("pnr"));
            if (pnr == null || pnr.trim().isEmpty()) {
                // allow query param fallback
                Map<String, String> q = parseQuery(ex.getRequestURI().getQuery());
                pnr = q.get("pnr");
            }
            OperationResult result = service.cancelTicket(pnr == null ? "" : pnr.trim());
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append("\"success\":").append(result.isSuccess()).append(",");
            sb.append("\"message\":").append(Json.escape(result.getMessage())).append(",");
            if (result.getTicket() != null) {
                sb.append("\"ticket\":").append(ticketJson(result.getTicket())).append(",");
            } else {
                sb.append("\"ticket\":null,");
            }
            sb.append("\"promotedPNRs\":[");
            List<String> promoted = result.getPromotedPNRs();
            for (int i = 0; i < promoted.size(); i++) {
                if (i > 0) {
                    sb.append(",");
                }
                sb.append(Json.escape(promoted.get(i)));
            }
            sb.append("]");
            sb.append("}");
            sendJson(ex, result.isSuccess() ? 200 : 400, sb.toString());
        }
    }

    private class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            String requestPath = ex.getRequestURI().getPath();
            if (requestPath.equals("/")) {
                requestPath = "/index.html";
            }
            // prevent traversal
            File file = new File(webRoot, requestPath.substring(1)).getCanonicalFile();
            if (!file.getPath().startsWith(webRoot.getCanonicalFile().getPath())) {
                sendText(ex, 403, "Forbidden", "text/plain; charset=utf-8");
                return;
            }
            if (!file.exists() || file.isDirectory()) {
                sendText(ex, 404, "Not found", "text/plain; charset=utf-8");
                return;
            }
            String mime = guessMime(file.getName());
            byte[] bytes = Files.readAllBytes(file.toPath());
            Headers headers = ex.getResponseHeaders();
            headers.set("Content-Type", mime);
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }

        private String guessMime(String name) {
            String lower = name.toLowerCase();
            if (lower.endsWith(".html") || lower.endsWith(".htm")) {
                return "text/html; charset=utf-8";
            }
            if (lower.endsWith(".css")) {
                return "text/css; charset=utf-8";
            }
            if (lower.endsWith(".js")) {
                return "application/javascript; charset=utf-8";
            }
            if (lower.endsWith(".json")) {
                return "application/json; charset=utf-8";
            }
            if (lower.endsWith(".png")) {
                return "image/png";
            }
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                return "image/jpeg";
            }
            if (lower.endsWith(".svg")) {
                return "image/svg+xml";
            }
            if (lower.endsWith(".ico")) {
                return "image/x-icon";
            }
            return "application/octet-stream";
        }
    }
}
