package is.hi.flight.repository;

import is.hi.flight.model.*;

import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for repository classes using an in-memory SQLite database.
 */
class RepositoryTest {

    private static DatabaseManager db;
    private FlightRepository flightRepo;
    private CustomerRepository customerRepo;
    private BookingRepository bookingRepo;

    @BeforeEach
    void setUp() {
        db = new DatabaseManager("jdbc:sqlite::memory:");
        db.initializeSchema();
        flightRepo = new FlightRepository(db);
        customerRepo = new CustomerRepository(db);
        bookingRepo = new BookingRepository(db);
    }


    class FlightRepoTests {

        @Test
        void saveAndFindAirport() {
            Airport kef = new Airport("KEF", "Iceland", "Reykjavik", "Keflavik");
            flightRepo.saveAirport(kef);
            Airport found = flightRepo.findAirportByCode("KEF");
            assertNotNull(found);
            assertEquals("Keflavik", found.getName());
            assertEquals("Iceland", found.getCountry());
        }

        @Test
        void findAllAirports() {
            flightRepo.saveAirport(new Airport("KEF", "Iceland", "Reykjavik", "Keflavik"));
            flightRepo.saveAirport(new Airport("LHR", "UK", "London", "Heathrow"));
            List<Airport> all = flightRepo.findAllAirports();
            assertEquals(2, all.size());
        }

        @Test
        void saveAndSearchFlights() {
            Airport kef = new Airport("KEF", "Iceland", "Reykjavik", "Keflavik");
            Airport lhr = new Airport("LHR", "UK", "London", "Heathrow");
            flightRepo.saveAirport(kef);
            flightRepo.saveAirport(lhr);

            Airline airline = new Airline("Icelandair", new BaggagePolicy("ECONOMY", 1, 23.0, 5000));
            flightRepo.saveAirline(airline);

            Route route = new Route(kef, lhr, "2026-06-01", "2026-06-01");
            Flight flight = new Flight("FI450", airline, null, route, "ECONOMY", 45000);
            flightRepo.saveFlight(flight);

            List<Flight> results = flightRepo.searchFlights("KEF", "LHR", "2026-06-01");
            assertEquals(1, results.size());
            assertEquals("FI450", results.get(0).getFlightNumber());
            assertEquals(45000, results.get(0).getCost());
        }

        @Test
        void searchNoResults() {
            Airport kef = new Airport("KEF", "Iceland", "Reykjavik", "Keflavik");
            Airport lhr = new Airport("LHR", "UK", "London", "Heathrow");
            flightRepo.saveAirport(kef);
            flightRepo.saveAirport(lhr);

            Airline airline = new Airline("Icelandair", null);
            flightRepo.saveAirline(airline);

            Route route = new Route(kef, lhr, "2026-06-01", "2026-06-01");
            Flight flight = new Flight("FI450", airline, null, route, "ECONOMY", 45000);
            flightRepo.saveFlight(flight);

            // Wrong date
            List<Flight> results = flightRepo.searchFlights("KEF", "LHR", "2026-07-01");
            assertTrue(results.isEmpty());

            // Wrong destination
            results = flightRepo.searchFlights("KEF", "CDG", "2026-06-01");
            assertTrue(results.isEmpty());
        }

        @Test
        void findByFlightNumber() {
            Airport kef = new Airport("KEF", "Iceland", "Reykjavik", "Keflavik");
            Airport lhr = new Airport("LHR", "UK", "London", "Heathrow");
            flightRepo.saveAirport(kef);
            flightRepo.saveAirport(lhr);
            Airline airline = new Airline("Icelandair", null);
            flightRepo.saveAirline(airline);

            Route route = new Route(kef, lhr, "2026-06-01", "2026-06-01");
            Flight flight = new Flight("FI450", airline, null, route, "ECONOMY", 45000);
            flightRepo.saveFlight(flight);

            Flight found = flightRepo.findByFlightNumber("FI450");
            assertNotNull(found);
            assertEquals(45000, found.getCost());
        }

        @Test
        void updateStatus() {
            Airport kef = new Airport("KEF", "Iceland", "Reykjavik", "Keflavik");
            Airport lhr = new Airport("LHR", "UK", "London", "Heathrow");
            flightRepo.saveAirport(kef);
            flightRepo.saveAirport(lhr);
            Airline airline = new Airline("Icelandair", null);
            flightRepo.saveAirline(airline);

            Route route = new Route(kef, lhr, "2026-06-01", "2026-06-01");
            Flight flight = new Flight("FI450", airline, null, route, "ECONOMY", 45000);
            flightRepo.saveFlight(flight);

            flightRepo.updateFlightStatus("FI450", "DELAYED");

            // Searching for SCHEDULED status should not return the delayed flight
            List<Flight> results = flightRepo.searchFlights("KEF", "LHR", "2026-06-01");
            assertTrue(results.isEmpty());
        }

        @Test
        void saveAndGetSeats() {
            Airline airline = new Airline("TestAir", null);
            flightRepo.saveAirline(airline);

            Aircraft ac = new Aircraft("AC1", "737", true, airline);
            ac.addSeat(new Seat("1A", true, false, "ECONOMY"));
            ac.addSeat(new Seat("1B", false, false, "ECONOMY"));
            ac.addSeat(new Seat("1C", false, true, "ECONOMY"));
            flightRepo.saveAircraft(ac);

            List<Seat> available = flightRepo.getAvailableSeats("AC1");
            assertEquals(3, available.size());

            // Mark one as taken
            flightRepo.updateSeatAvailability("1A", "AC1", false);
            available = flightRepo.getAvailableSeats("AC1");
            assertEquals(2, available.size());
        }
    }

    class CustomerRepoTests {

        @Test
        void saveAndFind() {
            Customer c = new Customer("C1", "Jón Jónsson", "jon@hi.is", "5551234");
            customerRepo.saveCustomer(c);
            Customer found = customerRepo.findById("C1");
            assertNotNull(found);
            assertEquals("Jón Jónsson", found.getFullName());
        }

        @Test
        void searchByName() {
            customerRepo.saveCustomer(new Customer("C1", "Jón Jónsson", "jon@hi.is", "5551234"));
            customerRepo.saveCustomer(new Customer("C2", "Anna Sigurðardóttir", "anna@hi.is", "5555678"));
            List<Customer> results = customerRepo.search("Jón");
            assertEquals(1, results.size());
            assertEquals("C1", results.get(0).getId());
        }

        @Test
        void searchByEmail() {
            customerRepo.saveCustomer(new Customer("C1", "Jón Jónsson", "jon@hi.is", "5551234"));
            List<Customer> results = customerRepo.search("jon@hi.is");
            assertEquals(1, results.size());
        }

        @Test
        @DisplayName("US18: Search returns empty for no match")
        void searchNoMatch() {
            customerRepo.saveCustomer(new Customer("C1", "Jón Jónsson", "jon@hi.is", "5551234"));
            List<Customer> results = customerRepo.search("xyz");
            assertTrue(results.isEmpty());
        }
    }

    class LoyaltyRepoTests {

        @Test
        void saveAndFind() {
            customerRepo.saveCustomer(new Customer("C1", "Test", "t@t.com", "123"));
            LoyaltyAccount la = new LoyaltyAccount("L1", "FF001", 5000, "GOLD");
            customerRepo.saveLoyaltyAccount(la, "C1");

            LoyaltyAccount found = customerRepo.findLoyaltyByCustomerId("C1");
            assertNotNull(found);
            assertEquals(5000, found.getPointsBalance());
            assertEquals("GOLD", found.getTier());
        }

        @Test
        void updatePoints() {
            customerRepo.saveCustomer(new Customer("C1", "Test", "t@t.com", "123"));
            LoyaltyAccount la = new LoyaltyAccount("L1", "FF001", 5000, "GOLD");
            customerRepo.saveLoyaltyAccount(la, "C1");

            customerRepo.updateLoyaltyPoints("L1", 8000);
            LoyaltyAccount found = customerRepo.findLoyaltyByCustomerId("C1");
            assertEquals(8000, found.getPointsBalance());
        }
    }


    class BookingRepoTests {

        @Test
        void saveAndFind() {
            customerRepo.saveCustomer(new Customer("C1", "Test", "t@t.com", "123"));
            Booking b = new Booking("BK-001", new Customer("C1", "Test", "t@t.com", "123"), true);
            b.setTotalCost(50000);
            bookingRepo.saveBooking(b);

            Booking found = bookingRepo.findByRef("BK-001");
            assertNotNull(found);
            assertEquals("PENDING", found.getStatus());
            assertEquals(50000, found.getTotalCost());
        }

        @Test
        void findByCustomer() {
            customerRepo.saveCustomer(new Customer("C1", "Test", "t@t.com", "123"));
            Booking b1 = new Booking("BK-001", new Customer("C1", "Test", "t@t.com", "123"), true);
            Booking b2 = new Booking("BK-002", new Customer("C1", "Test", "t@t.com", "123"), false);
            bookingRepo.saveBooking(b1);
            bookingRepo.saveBooking(b2);

            List<Booking> results = bookingRepo.findByCustomerId("C1");
            assertEquals(2, results.size());
        }

        @Test
        void updateStatus() {
            customerRepo.saveCustomer(new Customer("C1", "Test", "t@t.com", "123"));
            Booking b = new Booking("BK-001", new Customer("C1", "Test", "t@t.com", "123"), true);
            bookingRepo.saveBooking(b);

            bookingRepo.updateBookingStatus("BK-001", "CONFIRMED");
            Booking found = bookingRepo.findByRef("BK-001");
            assertEquals("CONFIRMED", found.getStatus());
        }

        @Test
        void savePassengers() {
            customerRepo.saveCustomer(new Customer("C1", "Test", "t@t.com", "123"));
            Booking b = new Booking("BK-001", new Customer("C1", "Test", "t@t.com", "123"), true);
            b.addPassenger(new Passenger("P1", "Alice", "1990-01-01"));
            b.addPassenger(new Passenger("P2", "Bob", "1991-02-02"));
            bookingRepo.saveBooking(b);

            List<Passenger> passengers = bookingRepo.findPassengersByBooking("BK-001");
            assertEquals(2, passengers.size());
        }
    }



    class DiscountRepoTests {

        @Test
        void saveAndFind() {
            DiscountCode dc = new DiscountCode("SAVE20", "PERCENTAGE", 20, "2026-01-01", "2026-12-31");
            bookingRepo.saveDiscountCode(dc);

            DiscountCode found = bookingRepo.findDiscountByCode("SAVE20");
            assertNotNull(found);
            assertEquals("PERCENTAGE", found.getType());
            assertEquals(20, found.getValue());
        }

        @Test
        void notFound() {
            assertNull(bookingRepo.findDiscountByCode("FAKE"));
        }
    }


    class NotificationRepoTests {

        @Test
        void saveAndFind() {
            customerRepo.saveCustomer(new Customer("C1", "Test", "t@t.com", "123"));
            Booking b = new Booking("BK-001", new Customer("C1", "Test", "t@t.com", "123"), true);
            bookingRepo.saveBooking(b);

            Notification n = new Notification("N1", "EMAIL", "Flight delayed", "BK-001");
            n.markSent();
            bookingRepo.saveNotification(n);

            List<Notification> found = bookingRepo.findNotificationsByBooking("BK-001");
            assertEquals(1, found.size());
            assertEquals("SENT", found.get(0).getStatus());
        }

        @Test
        void updateStatus() {
            customerRepo.saveCustomer(new Customer("C1", "Test", "t@t.com", "123"));
            Booking b = new Booking("BK-001", new Customer("C1", "Test", "t@t.com", "123"), true);
            bookingRepo.saveBooking(b);

            Notification n = new Notification("N1", "SMS", "Test", "BK-001");
            bookingRepo.saveNotification(n);
            bookingRepo.updateNotificationStatus("N1", "FAILED");

            List<Notification> found = bookingRepo.findNotificationsByBooking("BK-001");
            assertEquals("FAILED", found.get(0).getStatus());
        }
    }

    
    class PaymentRepoTests {

        @Test
        void saveAndFind() {
            customerRepo.saveCustomer(new Customer("C1", "Test", "t@t.com", "123"));
            Booking b = new Booking("BK-001", new Customer("C1", "Test", "t@t.com", "123"), true);
            bookingRepo.saveBooking(b);

            Payment p = new Payment("PAY1", 50000);
            p.markCompleted("2026-03-23T12:00:00");
            bookingRepo.savePayment(p, "BK-001");

            Payment found = bookingRepo.findPaymentByBooking("BK-001");
            assertNotNull(found);
            assertEquals(50000, found.getAmount());
            assertEquals("COMPLETED", found.getStatus());
        }
    }
}
