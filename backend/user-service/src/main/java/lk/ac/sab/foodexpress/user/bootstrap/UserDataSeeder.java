package lk.ac.sab.foodexpress.user.bootstrap;

import lk.ac.sab.foodexpress.common.security.UserRole;
import lk.ac.sab.foodexpress.user.domain.User;
import lk.ac.sab.foodexpress.user.domain.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Loads the demonstration accounts the first time the service starts against an
 * empty database. The ids produced here are referenced by the seed data of the other
 * services, so the whole platform lines up:
 *
 *   id 1  admin                     id 4-6  restaurant owners of restaurants 1-3
 *   id 2-3 customers                id 7-9  delivery riders
 *
 * Seeding is skipped when the table already has rows, so restarting a service during
 * the demonstration never duplicates or resets anything.
 */
@Component
public class UserDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(UserDataSeeder.class);
    private static final String DEMO_PASSWORD = "Pass@123";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserDataSeeder(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) {
            log.info("User database already contains {} accounts - skipping seed", users.count());
            return;
        }

        List<User> seed = List.of(
                create("Platform Administrator", "admin@foodexpress.lk", "Admin@123",
                        "0112345678", "Faculty of Computing, Belihuloya", UserRole.ADMIN),

                create("Kasun Perera", "kasun@example.com", DEMO_PASSWORD,
                        "0771234567", "42 Galle Road, Colombo 03", UserRole.CUSTOMER),
                create("Nimali Fernando", "nimali@example.com", DEMO_PASSWORD,
                        "0719876543", "15 Kandy Road, Kadawatha", UserRole.CUSTOMER),

                create("Spice Hut Owner", "owner.spicehut@example.com", DEMO_PASSWORD,
                        "0773334444", "88 Main Street, Ratnapura", UserRole.RESTAURANT_OWNER),
                create("Colombo Grill Owner", "owner.colombogrill@example.com", DEMO_PASSWORD,
                        "0775556666", "12 Marine Drive, Colombo 04", UserRole.RESTAURANT_OWNER),
                create("Ocean Basket Owner", "owner.oceanbasket@example.com", DEMO_PASSWORD,
                        "0777778888", "5 Beach Road, Negombo", UserRole.RESTAURANT_OWNER),

                create("Sunil Bandara", "rider.sunil@example.com", DEMO_PASSWORD,
                        "0761112222", "Pelmadulla", UserRole.RIDER),
                create("Dilan Jayasuriya", "rider.dilan@example.com", DEMO_PASSWORD,
                        "0762223333", "Balangoda", UserRole.RIDER),
                create("Ishara Silva", "rider.ishara@example.com", DEMO_PASSWORD,
                        "0763334444", "Embilipitiya", UserRole.RIDER));

        users.saveAll(seed);
        log.info("Seeded {} demonstration accounts. Admin login: admin@foodexpress.lk / Admin@123, "
                + "every other demo account uses {}", seed.size(), DEMO_PASSWORD);
    }

    private User create(String name, String email, String rawPassword,
                        String phone, String address, UserRole role) {
        return new User(name, email, passwordEncoder.encode(rawPassword), phone, address, role);
    }
}
