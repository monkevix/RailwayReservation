package railway;

import railway.config.AppConfig;
import railway.db.DatabaseManager;
import railway.service.DataAccessException;
import railway.service.InMemoryReservationService;
import railway.service.JdbcReservationService;
import railway.service.ReservationService;
import railway.ui.RailwayReservationUI;
import railway.web.WebServer;
public class Main {
    public static void main(String[] args) {
        AppConfig config = AppConfig.load();
        ReservationService service;

        if ("jdbc".equalsIgnoreCase(config.getStorage())) {
            try {
                DatabaseManager.configure(config.getDatabaseProperties());
                DatabaseManager.initializeSchema();
                DatabaseManager.seedTrainsIfEmpty();
                // Fail fast if the driver or connection setup is broken.
                new JdbcReservationService().getAllTrains();
                service = new JdbcReservationService();
                System.out.println("Storage: JDBC -> " + DatabaseManager.getUrl());
            } catch (Exception e) {
                System.out.println("Database unavailable (" + e.getMessage() + ").");
                System.out.println("Falling back to in-memory storage.");
                service = new InMemoryReservationService();
            }
        } else {
            service = new InMemoryReservationService();
            System.out.println("Storage: in-memory");
        }

        WebServer webServer = new WebServer(service, 8080);
        try {
            webServer.start();
            System.out.println("Web UI    : http://localhost:8080");
        } catch (Exception e) {
            System.out.println("Web server unavailable (" + e.getMessage() + ").");
        }

        boolean webOnly = args.length > 0
                && ("--web".equalsIgnoreCase(args[0]) || "web".equalsIgnoreCase(args[0]));
        if (webOnly) {
            System.out.println("Web server running. Press Ctrl+C to stop.");
            try {
                Thread.currentThread().join();
            } catch (InterruptedException ignored) {
                // exit
            }
        } else {
            new RailwayReservationUI(service).start();
        }
        webServer.stop();
    }
}
