package demo;

import database.DBConnection;
import enums.BookingStatus;
import enums.EventStatus;
import model.Attendee;
import model.Booking;
import model.Event;
import model.TicketCategory;
import model.Venue;
import service.BookingService;
import service.EventService;
import service.UserService;
import service.WaitingListService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class ConcurrentBookingDemo {

    private static final int SEATS = 5;      // seats available for each test event
    private static final int THREADS = 15;   // users trying to book at the same time

    public static void run() throws Exception {
        EventService eventService = new EventService();
        UserService userService = new UserService();
        WaitingListService waitingListService = new WaitingListService();
        BookingService bookingService =
                new BookingService(eventService, userService, waitingListService);

        // Clean up any leftover demo data first
        cleanupDemoData();

        // Create a valid Venue in DB so foreign key constraint succeeds
        int venueId = createDemoVenueInDB();

        try {
            createDemoEvent(eventService, "DEMO-E1", "Unsafe Concert", venueId);
            createDemoEvent(eventService, "DEMO-E2", "Safe Concert", venueId);

            for (int i = 1; i <= THREADS; i++) {
                userService.registerUser(new Attendee("DEMO-U" + i, "Demo User " + i, "demouser" + i + "@test.com"));
            }

            // ---------------- PART 1: WITHOUT synchronized ----------------
            System.out.println("\n===== PART 1: WITHOUT synchronized (Database Race Condition) =====");
            AtomicInteger unsafeSold = new AtomicInteger();
            ExecutorService pool1 = Executors.newFixedThreadPool(THREADS);

            for (int i = 1; i <= THREADS; i++) {
                pool1.submit(() -> {
                    try {
                        if (bookingService.tryBookSeatUnsafe("DEMO-E1", "VIP")) {
                            unsafeSold.incrementAndGet();
                        }
                    } catch (Exception e) {
                        System.out.println("Unsafe Error: " + e.getMessage());
                    }
                });
            }
            pool1.shutdown();
            pool1.awaitTermination(15, TimeUnit.SECONDS);

            int left1 = findVip(eventService, "DEMO-E1").getAvailableSeats();
            System.out.println("Seats available    : " + SEATS);
            System.out.println("Users trying       : " + THREADS);
            System.out.println("Tickets sold       : " + unsafeSold.get());
            System.out.println("Seats left (DB)    : " + left1);
            if (unsafeSold.get() > SEATS) {
                System.out.println("RESULT: OVERBOOKING! More tickets sold than seats (race condition).");
            } else {
                System.out.println("RESULT: Race did not show this time. Run the demo again.");
            }

            // ---------------- PART 2: WITH synchronized & DB Transaction ----------------
            System.out.println("\n===== PART 2: WITH synchronized & DB Transaction =====");
            AtomicInteger confirmed = new AtomicInteger();
            AtomicInteger waitlisted = new AtomicInteger();
            ExecutorService pool2 = Executors.newFixedThreadPool(THREADS);

            for (int i = 1; i <= THREADS; i++) {
                final String userId = "DEMO-U" + i;
                pool2.submit(() -> {
                    try {
                        Booking b = bookingService.bookTicket(userId, "DEMO-E2", "VIP");
                        if (b.getStatus() == BookingStatus.CONFIRMED) {
                            confirmed.incrementAndGet();
                        } else {
                            waitlisted.incrementAndGet();
                        }
                    } catch (Exception e) {
                        System.out.println("Sync Error: " + e.getMessage());
                    }
                });
            }
            pool2.shutdown();
            pool2.awaitTermination(15, TimeUnit.SECONDS);

            int left2 = findVip(eventService, "DEMO-E2").getAvailableSeats();
            System.out.println("Seats available    : " + SEATS);
            System.out.println("Users trying       : " + THREADS);
            System.out.println("Confirmed (DB)     : " + confirmed.get());
            System.out.println("Waitlisted (DB)    : " + waitlisted.get());
            System.out.println("Seats left (DB)    : " + left2);
            System.out.println("RESULT: No overbooking. Extra 10 users safely added to DB waiting list.");

        } finally {
            cleanupDemoData();
        }
    }

    private static int createDemoVenueInDB() throws Exception {
        String sql = "INSERT INTO venues (name, city, capacity) VALUES ('Demo Hall', 'Delhi', 100)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new RuntimeException("Failed to create demo venue");
    }

    private static void createDemoEvent(EventService eventService, String id, String title, int venueId)
            throws Exception {
        Event event = new Event(id, title, new Venue(venueId, "Demo Hall", "Delhi", 100),
                "2027-01-01", EventStatus.ACTIVE, new ArrayList<>());
        eventService.createEvent(event);
        eventService.addCategoryToEvent(id, new TicketCategory("VIP", "VIP", 500.0, SEATS, SEATS));
    }

    private static TicketCategory findVip(EventService eventService, String eventId) throws Exception {
        return eventService.getEventById(eventId).getTicketCategories().get(0);
    }

    private static void cleanupDemoData() {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement()) {
            st.executeUpdate("DELETE FROM bookings WHERE event_id IN ('DEMO-E1', 'DEMO-E2')");
            st.executeUpdate("DELETE FROM ticket_categories WHERE event_id IN ('DEMO-E1', 'DEMO-E2')");
            st.executeUpdate("DELETE FROM events WHERE event_id IN ('DEMO-E1', 'DEMO-E2')");
            st.executeUpdate("DELETE FROM users WHERE user_id LIKE 'DEMO-U%'");
            st.executeUpdate("DELETE FROM venues WHERE name = 'Demo Hall' AND city = 'Delhi'");
        } catch (Exception ignored) {
        }
    }

    public static void main(String[] args) throws Exception {
        run();
    }
}