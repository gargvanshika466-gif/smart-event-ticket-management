package service;

import database.DBConnection;
import enums.BookingStatus;
import enums.EventStatus;
import exception.DuplicateBookingException;
import exception.EventNotFoundException;
import exception.InvalidInputException;
import exception.SeatNotAvailableException;
import model.Booking;
import model.Event;
import model.TicketCategory;
import model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BookingService {

    private final EventService eventService;
    private final UserService userService;
    private final WaitingListService waitingListService;
    private boolean waitlistEnabled = true;

    public BookingService(EventService eventService, UserService userService,
                          WaitingListService waitingListService) {
        this.eventService = eventService;
        this.userService = userService;
        this.waitingListService = waitingListService;
    }

    public void setWaitlistEnabled(boolean enabled) {
        this.waitlistEnabled = enabled;
    }

    // ======================= BOOK (JDBC + TRANSACTION + SYNC) =======================
    public synchronized Booking bookTicket(String userId, String eventId, String categoryId)
            throws InvalidInputException, EventNotFoundException,
            DuplicateBookingException, SeatNotAvailableException {

        if (isEmpty(userId) || isEmpty(eventId) || isEmpty(categoryId)) {
            throw new InvalidInputException("User, event and category ids cannot be empty");
        }

        // Verify user, event, and category exist
        User user = userService.getUserById(userId);
        Event event = eventService.getEventById(eventId);
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.COMPLETED) {
            throw new InvalidInputException("Event is not active: " + eventId);
        }
        TicketCategory category = findCategory(event, categoryId);
        if (category == null) {
            throw new InvalidInputException("Category not found: " + categoryId);
        }

        String bookingId = generateBookingId();
        Booking booking = new Booking(bookingId, user, event, category, null, null);

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false); // Start DB transaction

            try {
                // 1. Persistent duplicate booking check in DB
                if (hasActiveBookingInDB(con, userId, eventId)) {
                    throw new DuplicateBookingException(
                            "User " + userId + " already has an active/waitlisted booking for event " + eventId);
                }

                // 2. Lock row and read latest available_seats from DB
                int availableSeats = getAvailableSeatsForUpdate(con, eventId, categoryId);

                if (availableSeats > 0) {
                    // Decrement seat in DB
                    updateSeatsInDB(con, eventId, categoryId, availableSeats - 1);
                    category.setAvailableSeats(availableSeats - 1);

                    booking.setStatus(BookingStatus.CONFIRMED);
                    booking.setTicketCode(makeTicketCode(booking));
                } else if (waitlistEnabled) {
                    waitingListService.addToWaitlist(eventId + ":" + categoryId, booking);
                    booking.setStatus(BookingStatus.WAITLISTED);
                    booking.setTicketCode(null);
                } else {
                    throw new SeatNotAvailableException("No seats left in category " + category.getName());
                }

                // 3. Insert booking record into DB
                insertBookingInDB(con, booking);

                con.commit(); // Commit transaction
                return booking;

            } catch (Exception e) {
                con.rollback(); // Undo partial changes on any failure
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error during ticket booking: " + e.getMessage(), e);
        }
    }

    // ======================= CANCEL (JDBC + AUTO-PROMOTE WAITLIST) =======================
    public synchronized void cancelBooking(String bookingId) throws InvalidInputException {
        if (isEmpty(bookingId)) {
            throw new InvalidInputException("Booking id cannot be empty");
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                // 1. Fetch existing booking with row lock
                String selectSql = "SELECT user_id, event_id, category_id, status FROM bookings WHERE booking_id = ? FOR UPDATE";
                String eventId;
                String categoryId;
                BookingStatus currentStatus;

                try (PreparedStatement ps = con.prepareStatement(selectSql)) {
                    ps.setString(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new InvalidInputException("Booking not found: " + bookingId);
                        }
                        eventId = rs.getString("event_id");
                        categoryId = rs.getString("category_id");
                        currentStatus = BookingStatus.valueOf(rs.getString("status"));
                    }
                }

                if (currentStatus == BookingStatus.CANCELLED) {
                    throw new InvalidInputException("Booking already cancelled: " + bookingId);
                }

                // 2. Mark booking as CANCELLED and clear ticket_code
                String cancelSql = "UPDATE bookings SET status = 'CANCELLED', ticket_code = NULL WHERE booking_id = ?";
                try (PreparedStatement ps = con.prepareStatement(cancelSql)) {
                    ps.setString(1, bookingId);
                    ps.executeUpdate();
                }

                // 3. If it was CONFIRMED, either promote next waitlisted user OR free the seat
                if (currentStatus == BookingStatus.CONFIRMED) {
                    String nextWaitlistedId = waitingListService.getNextWaitlistedBookingId(con, eventId, categoryId);

                    if (nextWaitlistedId != null) {
                        String newTicketCode = "TKT-" + eventId + "-" + nextWaitlistedId;
                        String promoteSql = "UPDATE bookings SET status = 'CONFIRMED', ticket_code = ? WHERE booking_id = ?";
                        try (PreparedStatement ps = con.prepareStatement(promoteSql)) {
                            ps.setString(1, newTicketCode);
                            ps.setString(2, nextWaitlistedId);
                            ps.executeUpdate();
                        }
                    } else {
                        int currentSeats = getAvailableSeatsForUpdate(con, eventId, categoryId);
                        updateSeatsInDB(con, eventId, categoryId, currentSeats + 1);
                    }
                }

                con.commit();
            } catch (Exception e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error during booking cancellation: " + e.getMessage(), e);
        }
    }

    // ======================= VIEW (JDBC) =======================
    public Booking getBooking(String bookingId) {
        String sql = "SELECT * FROM bookings WHERE booking_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRowToBooking(rs);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error fetching booking " + bookingId + ": " + e.getMessage(), e);
        }
        return null;
    }

    public List<Booking> getBookingsByUser(String userId) {
        List<Booking> result = new ArrayList<>();
        String sql = "SELECT * FROM bookings WHERE user_id = ? ORDER BY created_at DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRowToBooking(rs));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error fetching bookings for user " + userId + ": " + e.getMessage(), e);
        }
        return result;
    }

    // ======================= DEMO ONLY (UNSAFE DB SEAT BOOKING) =======================
    // Deliberately NOT synchronized and no transaction lock, to demonstrate DB race condition
    public boolean tryBookSeatUnsafe(String eventId, String categoryId) throws Exception {
        try (Connection con = DBConnection.getConnection()) {
            String selectSql = "SELECT available_seats FROM ticket_categories WHERE event_id = ? AND category_id = ?";
            int seats = 0;
            try (PreparedStatement ps = con.prepareStatement(selectSql)) {
                ps.setString(1, eventId);
                ps.setString(2, categoryId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        seats = rs.getInt("available_seats");
                    }
                }
            }

            if (seats > 0) {
                Thread.sleep(15); // Widen race window across concurrent threads
                updateSeatsInDB(con, eventId, categoryId, seats - 1);
                return true;
            }
            return false;
        }
    }

    // ======================= PRIVATE JDBC HELPERS =======================
    private boolean hasActiveBookingInDB(Connection con, String userId, String eventId) throws SQLException {
        String sql = "SELECT 1 FROM bookings WHERE user_id = ? AND event_id = ? AND status != 'CANCELLED' LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setString(2, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private int getAvailableSeatsForUpdate(Connection con, String eventId, String categoryId)
            throws SQLException, InvalidInputException {
        String sql = "SELECT available_seats FROM ticket_categories WHERE event_id = ? AND category_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, eventId);
            ps.setString(2, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("available_seats");
                }
            }
        }
        throw new InvalidInputException("Category not found in DB: " + categoryId);
    }

    private void updateSeatsInDB(Connection con, String eventId, String categoryId, int newSeats) throws SQLException {
        String sql = "UPDATE ticket_categories SET available_seats = ? WHERE event_id = ? AND category_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, newSeats);
            ps.setString(2, eventId);
            ps.setString(3, categoryId);
            ps.executeUpdate();
        }
    }

    private void insertBookingInDB(Connection con, Booking booking) throws SQLException {
        String sql = "INSERT INTO bookings (booking_id, user_id, event_id, category_id, status, ticket_code) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, booking.getBookingId());
            ps.setString(2, booking.getUser().getId());
            ps.setString(3, booking.getEvent().getId());
            ps.setString(4, booking.getCategory().getId());
            ps.setString(5, booking.getStatus().name());
            ps.setString(6, booking.getTicketCode());
            ps.executeUpdate();
        }
    }

    private Booking mapRowToBooking(ResultSet rs) throws Exception {
        String bookingId = rs.getString("booking_id");
        String userId = rs.getString("user_id");
        String eventId = rs.getString("event_id");
        String categoryId = rs.getString("category_id");
        BookingStatus status = BookingStatus.valueOf(rs.getString("status"));
        String ticketCode = rs.getString("ticket_code");

        User user = userService.getUserById(userId);
        Event event = eventService.getEventById(eventId);
        TicketCategory category = findCategory(event, categoryId);

        return new Booking(bookingId, user, event, category, status, ticketCode);
    }

    private TicketCategory findCategory(Event event, String categoryId) {
        for (TicketCategory c : event.getTicketCategories()) {
            if (c.getId().equals(categoryId)) {
                return c;
            }
        }
        return null;
    }

    private String generateBookingId() {
        return "B-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String makeTicketCode(Booking booking) {
        return "TKT-" + booking.getEvent().getId() + "-" + booking.getBookingId();
    }

    private boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }
}