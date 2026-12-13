import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import enums.EventStatus;
import exception.DuplicateBookingException;
import exception.EventNotFoundException;
import exception.InvalidInputException;
import exception.SeatNotAvailableException;

import model.Attendee;
import model.Booking;
import model.Event;
import model.TicketCategory;
import model.Venue;

import service.BookingService;
import service.EventService;
import service.UserService;
import service.VenueService;
import service.WaitingListService;

import util.InputValidator;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);

    private static final EventService eventService = new EventService();
    private static final UserService userService = new UserService();
    private static final VenueService venueService = new VenueService();
    private static final WaitingListService waitingListService = new WaitingListService();

    private static final BookingService bookingService =
            new BookingService(eventService, userService, waitingListService);

    public static void main(String[] args) {

        System.out.println("====================================================");
        System.out.println("   EVENT TICKETING & CONCURRENT BOOKING SYSTEM");
        System.out.println("====================================================");

        boolean running = true;

        while (running) {

            printMainMenu();

            int choice = getIntInput("Choose an option (1-4): ");

            try {
                switch (choice) {

                    case 1:
                        handleAdminMenu();
                        break;

                    case 2:
                        handleAttendeeMenu();
                        break;

                    case 3:
                        runConcurrentDemo();
                        break;

                    case 4:
                        System.out.println("\nSystem is shutting down. Thank you!");
                        running = false;
                        break;

                    default:
                        System.out.println("[Error] Invalid option! Please enter a number between 1 and 4.");
                }
            } catch (RuntimeException e) {
                handleSystemError(e);
            }
        }

        scanner.close();
    }

    // ======================= MENUS =======================

    private static void printMainMenu() {

        System.out.println("\n------------------- MAIN MENU -------------------");
        System.out.println("1. Admin / Organizer Menu");
        System.out.println("2. Attendee Menu");
        System.out.println("3. Run Concurrent Booking Demo");
        System.out.println("4. Exit");
        System.out.println("-------------------------------------------------");
    }

    private static void handleAdminMenu() {

        boolean back = false;

        while (!back) {

            System.out.println("\n--- ADMIN / ORGANIZER MENU ---");
            System.out.println("1. Create New Event");
            System.out.println("2. Add Ticket Category to Event");
            System.out.println("3. View All Events");
            System.out.println("4. Back to Main Menu");

            int choice = getIntInput("Choose an option: ");

            try {
                switch (choice) {

                    case 1:
                        createEvent();
                        break;

                    case 2:
                        addCategory();
                        break;

                    case 3:
                        printEvents("ALL EVENTS", eventService.getAllEvents());
                        break;

                    case 4:
                        back = true;
                        break;

                    default:
                        System.out.println("[Warning] Please choose a valid option (1-4).");
                }
            } catch (RuntimeException e) {
                handleSystemError(e);
            }
        }
    }

    private static void handleAttendeeMenu() {

        boolean back = false;

        while (!back) {

            System.out.println("\n--- ATTENDEE MENU ---");
            System.out.println("1. Register New Attendee");
            System.out.println("2. View Available Events");
            System.out.println("3. Search Events (by ID or title)");
            System.out.println("4. View Upcoming Events");
            System.out.println("5. View Events Sorted by Date");
            System.out.println("6. View Events Sorted by Ticket Price");
            System.out.println("7. Book Ticket");
            System.out.println("8. Cancel Booking");
            System.out.println("9. View My Bookings");
            System.out.println("10. Back to Main Menu");

            int choice = getIntInput("Choose an option: ");

            try {
                switch (choice) {

                    case 1:
                        registerAttendee();
                        break;

                    case 2:
                        printEvents("AVAILABLE EVENTS", eventService.getAllEvents());
                        break;

                    case 3:
                        System.out.print("Enter keyword: ");
                        String keyword = scanner.nextLine();
                        printEvents("SEARCH RESULTS", eventService.searchEvents(keyword));
                        break;

                    case 4:
                        printEvents("UPCOMING EVENTS", eventService.getUpcomingEvents());
                        break;

                    case 5:
                        printEvents("EVENTS SORTED BY DATE", eventService.sortEventsByDate());
                        break;

                    case 6:
                        printEvents("EVENTS SORTED BY TICKET PRICE", eventService.sortEventsByTicketPrice());
                        break;

                    case 7:
                        bookTicket();
                        break;

                    case 8:
                        cancelBooking();
                        break;

                    case 9:
                        viewMyBookings();
                        break;

                    case 10:
                        back = true;
                        break;

                    default:
                        System.out.println("[Warning] Please choose a valid option (1-10).");
                }
            } catch (RuntimeException e) {
                handleSystemError(e);
            }
        }
    }

    // ======================= ADMIN ACTIONS =======================

    private static void createEvent() {

        System.out.println("\n--- CREATE EVENT ---");

        try {
            System.out.print("Enter Event ID (letters, digits, - or _): ");
            String eventId = scanner.nextLine().trim();
            InputValidator.validateId(eventId, "Event ID");

            System.out.print("Enter Event Name: ");
            String name = scanner.nextLine().trim();
            InputValidator.validateNotEmpty(name, "Event name");
            InputValidator.validateMaxLength(name, "Event name", 150);

            System.out.print("Enter Venue Name: ");
            String venueName = scanner.nextLine().trim();

            System.out.print("Enter Venue City: ");
            String city = scanner.nextLine().trim();

            int venueCapacity = getIntInput("Enter Venue Capacity: ");

            System.out.print("Enter Event Date (YYYY-MM-DD): ");
            String date = scanner.nextLine().trim();
            InputValidator.validateDate(date);

            // saves the venue in the database (or reuses it) and gives us its id
            Venue venue = venueService.getOrCreateVenue(venueName, city, venueCapacity);

            Event event = new Event(
                    eventId,
                    name,
                    venue,
                    date,
                    EventStatus.ACTIVE,
                    new ArrayList<TicketCategory>()
            );

            eventService.createEvent(event);

            System.out.println("[Success] Event created successfully!");

        } catch (InvalidInputException e) {

            System.out.println("[Error] " + e.getMessage());
        }
    }

    private static void addCategory() {

        System.out.println("\n--- ADD TICKET CATEGORY ---");

        try {
            System.out.print("Enter Event ID: ");
            String eventId = scanner.nextLine().trim();
            InputValidator.validateNotEmpty(eventId, "Event ID");

            Event event = eventService.getEventById(eventId);

            System.out.print("Enter Category Name (one word, e.g. VIP): ");
            String categoryName = scanner.nextLine().trim();
            InputValidator.validateId(categoryName, "Category name");

            double price = getDoubleInput("Enter Ticket Price (INR): ");

            int seats = getIntInput("Enter Total Seats: ");
            InputValidator.validateSeatCount(seats);

            String categoryId = eventId + "-" + categoryName;
            InputValidator.validateMaxLength(categoryId, "Category ID", 50);

            // category must be new, and all categories together must fit in the venue
            int alreadyPlanned = 0;
            for (TicketCategory existing : event.getTicketCategories()) {
                if (existing.getId().equalsIgnoreCase(categoryId)) {
                    throw new InvalidInputException("Category already exists: " + categoryId);
                }
                alreadyPlanned += existing.getTotalSeats();
            }

            int venueCapacity = event.getVenue().getCapacity();
            if (alreadyPlanned + seats > venueCapacity) {
                throw new InvalidInputException(
                        "Total seats (" + (alreadyPlanned + seats) + ") cannot exceed venue capacity ("
                                + venueCapacity + ")");
            }

            TicketCategory category = new TicketCategory(
                    categoryId,
                    categoryName,
                    price,
                    seats,
                    seats
            );

            eventService.addCategoryToEvent(eventId, category);

            System.out.println("[Success] Ticket category added successfully! Category ID: " + categoryId);

        } catch (EventNotFoundException | InvalidInputException e) {

            System.out.println("[Error] " + e.getMessage());
        }
    }

    // ======================= ATTENDEE ACTIONS =======================

    private static void registerAttendee() {

        System.out.println("\n--- REGISTER ATTENDEE ---");

        try {
            System.out.print("Enter User ID (letters, digits, - or _): ");
            String userId = scanner.nextLine().trim();
            InputValidator.validateId(userId, "User ID");

            System.out.print("Enter Your Name: ");
            String userName = scanner.nextLine().trim();
            InputValidator.validateNotEmpty(userName, "Name");
            InputValidator.validateMaxLength(userName, "Name", 100);

            System.out.print("Enter Email ID: ");
            String email = scanner.nextLine().trim();
            InputValidator.validateMaxLength(email, "Email", 150);

            Attendee attendee = new Attendee(userId, userName, email);

            userService.registerUser(attendee);

            System.out.println("[Success] Attendee registered successfully!");

        } catch (InvalidInputException e) {

            System.out.println("[Error] " + e.getMessage());
        }
    }

    private static void bookTicket() {

        System.out.println("\n--- BOOK TICKET ---");

        try {
            System.out.print("Enter Attendee ID: ");
            String userId = scanner.nextLine().trim();
            InputValidator.validateNotEmpty(userId, "User ID");

            System.out.print("Enter Event ID: ");
            String eventId = scanner.nextLine().trim();
            InputValidator.validateNotEmpty(eventId, "Event ID");

            Event event = eventService.getEventById(eventId);

            if (event.getTicketCategories().isEmpty()) {
                System.out.println("[Error] This event has no ticket categories yet.");
                return;
            }

            System.out.println("\nAvailable Ticket Categories:");

            for (TicketCategory category : event.getTicketCategories()) {
                System.out.println(
                        category.getId() + " - " +
                                category.getName() +
                                " | Price: " + category.getPrice() +
                                " | Available Seats: " + category.getAvailableSeats()
                );
            }

            System.out.print("\nEnter Category ID: ");
            String categoryId = scanner.nextLine().trim();

            Booking booking = bookingService.bookTicket(userId, eventId, categoryId);

            System.out.println("\nBooking Successful!");
            System.out.println("Booking ID: " + booking.getBookingId());
            System.out.println("Status: " + booking.getStatus());

            if (booking.getTicketCode() != null) {
                System.out.println("Ticket Code: " + booking.getTicketCode());
            } else {
                System.out.println("No seats left, so you are on the waiting list.");
            }

        } catch (InvalidInputException | EventNotFoundException |
                 DuplicateBookingException | SeatNotAvailableException e) {

            System.out.println("\n[Error] " + e.getMessage());
        }
    }

    private static void cancelBooking() {

        System.out.println("\n--- CANCEL BOOKING ---");

        try {
            System.out.print("Enter Booking ID: ");
            String bookingId = scanner.nextLine().trim();

            bookingService.cancelBooking(bookingId);

            System.out.println("\nBooking cancelled successfully!");

        } catch (InvalidInputException e) {

            System.out.println("\n[Error] " + e.getMessage());
        }
    }

    private static void viewMyBookings() {

        System.out.println("\n--- MY BOOKINGS ---");

        try {
            System.out.print("Enter Attendee ID: ");
            String userId = scanner.nextLine().trim();
            InputValidator.validateNotEmpty(userId, "User ID");

            userService.getUserById(userId);

            List<Booking> myBookings = bookingService.getBookingsByUser(userId);

            if (myBookings.isEmpty()) {
                System.out.println("No bookings found.");
            } else {
                for (Booking booking : myBookings) {
                    printBooking(booking);
                }
            }

        } catch (InvalidInputException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    // ======================= CONCURRENT DEMO =======================

    private static void runConcurrentDemo() {

        System.out.println("\n--- CONCURRENT BOOKING DEMO ---");

        try {
            demo.ConcurrentBookingDemo.run();
        } catch (RuntimeException e) {
            handleSystemError(e);
        } catch (Exception e) {
            System.out.println("[Error] Demo failed: " + e.getMessage());
        }
    }

    // ======================= PRINT HELPERS =======================

    private static void printEvents(String title, List<Event> events) {

        System.out.println("\n--- " + title + " ---");

        if (events.isEmpty()) {
            System.out.println("No events found.");
            return;
        }

        for (Event event : events) {
            System.out.println(event);
        }
    }

    private static void printBooking(Booking booking) {

        String category = (booking.getCategory() == null) ? "-" : booking.getCategory().getId();

        String line = booking.getBookingId()
                + " | Event: " + booking.getEvent().getId()
                + " | Category: " + category
                + " | Status: " + booking.getStatus();

        if (booking.getTicketCode() != null) {
            line += " | Ticket: " + booking.getTicketCode();
        }

        System.out.println(line);
    }

    // ======================= ERROR HANDLING =======================

    // Database problems arrive as RuntimeException (the services wrap SQLException).
    // We show a clear message and go back to the menu instead of crashing.
    private static void handleSystemError(RuntimeException e) {

        SQLException sql = findSqlCause(e);

        if (sql instanceof java.sql.SQLIntegrityConstraintViolationException) {
            System.out.println("[Database Error] This data already exists or breaks a database rule.");
            System.out.println("                 Details: " + sql.getMessage());
        } else if (sql != null) {
            System.out.println("[Database Error] " + e.getMessage());
            System.out.println("                 Check that MySQL is running and DB_PASSWORD is set.");
        } else {
            System.out.println("[System Error] " + e.getMessage());
        }

        System.out.println("Returning to the menu...");
    }

    // walks through the chain of causes and returns the SQLException, if there is one
    private static SQLException findSqlCause(Throwable error) {

        Throwable current = error;

        while (current != null) {
            if (current instanceof SQLException) {
                return (SQLException) current;
            }
            current = current.getCause();
        }
        return null;
    }

    // ======================= INPUT HELPERS =======================

    private static int getIntInput(String prompt) {

        while (true) {

            try {

                System.out.print(prompt);

                return Integer.parseInt(scanner.nextLine().trim());

            } catch (NumberFormatException e) {

                System.out.println("[Input Error] Please enter a valid number.");
            }
        }
    }

    private static double getDoubleInput(String prompt) {

        while (true) {

            try {

                System.out.print(prompt);

                return Double.parseDouble(scanner.nextLine().trim());

            } catch (NumberFormatException e) {

                System.out.println("[Input Error] Please enter a valid amount.");
            }
        }
    }
}