package ma.amine.bookspace.config;

import static ma.amine.bookspace.room.Equipment.PROJECTOR;
import static ma.amine.bookspace.room.Equipment.SCREEN;
import static ma.amine.bookspace.room.Equipment.SPEAKERS;
import static ma.amine.bookspace.room.Equipment.VIDEO_CONFERENCE;
import static ma.amine.bookspace.room.Equipment.WHITEBOARD;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.amine.bookspace.booking.Booking;
import ma.amine.bookspace.booking.BookingRepository;
import ma.amine.bookspace.room.Room;
import ma.amine.bookspace.room.RoomRepository;
import ma.amine.bookspace.user.Role;
import ma.amine.bookspace.user.User;
import ma.amine.bookspace.user.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fake rooms, users and bookings, created only when there is no room and no booking yet.
 * Bookings are saved directly: half of them are in the past, which the API refuses.
 */
@Slf4j
@Component
@Profile("dev")
@Order(2)
@RequiredArgsConstructor
public class DemoData implements ApplicationRunner {

    private static final int BOOKINGS = 60;
    private static final int[] DURATIONS_MINUTES = {30, 60, 60, 90, 120, 180};

    private final RoomRepository rooms;
    private final BookingRepository bookings;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (rooms.count() > 0 || bookings.count() > 0) {
            return;
        }
        List<Room> allRooms = rooms.saveAll(demoRooms());
        List<User> people = demoUsers();
        createBookings(allRooms, people);
        log.info("Demo data: {} rooms, {} bookings", allRooms.size(), BOOKINGS);
    }

    private List<Room> demoRooms() {
        return List.of(
                new Room("Atlas", "Grande salle de conférence", 40, 0,
                        Set.of(PROJECTOR, VIDEO_CONFERENCE, SPEAKERS, SCREEN)),
                new Room("Toubkal", "Salle de formation", 24, 1, Set.of(PROJECTOR, WHITEBOARD)),
                new Room("Sahara", "Salle de réunion avec visio", 12, 1, Set.of(VIDEO_CONFERENCE, SCREEN, WHITEBOARD)),
                new Room("Oasis", "Petit espace calme", 4, 1, Set.of(WHITEBOARD)),
                new Room("Médina", "Salle de créativité", 10, 2, Set.of(WHITEBOARD, SCREEN)),
                new Room("Rif", "Salle d'entretien", 3, 2, Set.of(SCREEN)),
                new Room("Essaouira", "Salle de réunion", 8, 3, Set.of(PROJECTOR, VIDEO_CONFERENCE)),
                new Room("Agdal", "Auditorium", 80, 0, Set.of(PROJECTOR, SPEAKERS, SCREEN)));
    }

    /** The demo user and ten others, who share the demo user's password. */
    private List<User> demoUsers() {
        List<User> people = new ArrayList<>();
        users.findByEmail("user@bookspace.local").ifPresent(people::add);
        String hash = passwordEncoder.encode(environment.getRequiredProperty("app.demo.user-password"));
        for (String name : List.of("Salma Alaoui", "Youssef Benali", "Imane Chraibi", "Omar Idrissi",
                "Nadia Berrada", "Karim Tazi", "Hind Lahlou", "Mehdi Fassi", "Sara Amrani", "Anas Kettani")) {
            String email = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                    .toLowerCase().replace(' ', '.') + "@bookspace.local";
            people.add(users.findByEmail(email)
                    .orElseGet(() -> users.save(new User(name, email, hash, Role.USER))));
        }
        return people;
    }

    /** Random bookings from 7 days ago to 6 days ahead, without overlap; one in ten is cancelled. */
    private void createBookings(List<Room> allRooms, List<User> people) {
        Random random = new Random(42);
        String[] titles = {"Point d'équipe", "Revue de sprint", "Atelier produit", "Entretien", "Formation",
                "Présentation client", "Rétrospective", "Comité de pilotage"};
        LocalDate firstDay = LocalDate.now(clock).minusDays(7);
        List<Booking> created = new ArrayList<>();
        while (created.size() < BOOKINGS) {
            Room room = allRooms.get(random.nextInt(allRooms.size()));
            // Between 08:00 and 17:00, so that even 3 hours end by 20:00.
            LocalDateTime start = firstDay.plusDays(random.nextInt(14)).atTime(8, 0)
                    .plusMinutes(30L * random.nextInt(19));
            LocalDateTime end = start.plusMinutes(DURATIONS_MINUTES[random.nextInt(DURATIONS_MINUTES.length)]);
            boolean taken = created.stream().anyMatch(b -> b.getRoom() == room
                    && b.getStart().isBefore(end) && b.getEnd().isAfter(start));
            if (taken) {
                continue;
            }
            // The first user is the demo account: give it more bookings than the others.
            User user = people.get(created.size() % 6 == 0 ? 0 : random.nextInt(people.size()));
            Booking booking = new Booking(room, user, titles[random.nextInt(titles.length)], start, end,
                    1 + random.nextInt(room.getCapacity()));
            if (created.size() % 10 == 9) {
                booking.cancel();
            }
            created.add(booking);
        }
        bookings.saveAll(created);
    }
}
