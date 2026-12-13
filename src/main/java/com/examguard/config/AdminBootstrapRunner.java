
package com.examguard.config;

import java.io.Console;
import java.util.Arrays;
import java.util.Set;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.examguard.user.Role;
import com.examguard.user.RoleName;
import com.examguard.user.RoleRepository;
import com.examguard.user.User;
import com.examguard.user.UserRepository;

@Component
@ConditionalOnProperty(
        prefix = "app.bootstrap-admin",
        name = "enabled",
        havingValue = "true"
)
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    public AdminBootstrapRunner(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            TransactionTemplate transactionTemplate
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {

        if (userRepository.existsByRoles_Name(RoleName.ADMIN)) {
            System.out.println(
                    "An ADMIN account already exists. Bootstrap skipped."
            );
            return;
        }

        final String username = requiredEnvironmentVariable(
                "APP_BOOTSTRAP_ADMIN_USERNAME"
        );

        final String email = requiredEnvironmentVariable(
                "APP_BOOTSTRAP_ADMIN_EMAIL"
        );

        final String firstName = requiredEnvironmentVariable(
                "APP_BOOTSTRAP_ADMIN_FIRST_NAME"
        );

        final String lastName = System.getenv(
                "APP_BOOTSTRAP_ADMIN_LAST_NAME"
        ) == null ? "" :
                System.getenv("APP_BOOTSTRAP_ADMIN_LAST_NAME").trim();

        Console console = System.console();

        if (console == null) {
            throw new IllegalStateException(
                    "Console unavailable. Start the application directly "
                    + "from Windows CMD."
            );
        }

        char[] passwordCharacters = console.readPassword(
                "Enter the initial ADMIN password: "
        );

        if (passwordCharacters == null
                || passwordCharacters.length < 12) {

            if (passwordCharacters != null) {
                Arrays.fill(passwordCharacters, '\0');
            }

            throw new IllegalArgumentException(
                    "ADMIN password must contain at least 12 characters."
            );
        }

        final String rawPassword = new String(passwordCharacters);
        Arrays.fill(passwordCharacters, '\0');

        try {
            transactionTemplate.executeWithoutResult(status -> {

                if (userRepository.existsByRoles_Name(RoleName.ADMIN)) {
                    System.out.println(
                            "An ADMIN account already exists. Bootstrap skipped."
                    );
                    return;
                }

                if (userRepository.existsByUsername(username)
                        || userRepository.existsByEmail(email)) {
                    throw new IllegalStateException(
                            "The supplied username or email already exists."
                    );
                }

                Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "ADMIN role not found in database."
                                )
                        );

                User admin = new User();

                admin.setFirstName(firstName);
                admin.setLastName(lastName);
                admin.setUsername(username);
                admin.setEmail(email);
                admin.setPasswordHash(
                        passwordEncoder.encode(rawPassword)
                );
                admin.setActive(true);
                admin.setEmailVerified(false);
                admin.setRoles(Set.of(adminRole));

                userRepository.save(admin);

                System.out.println(
                        "Initial ADMIN account created successfully."
                );
            });

        } finally {
            // Release the local reference after use.
            // The original character array was already cleared.
        }
    }

    private String requiredEnvironmentVariable(String name) {

        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required environment variable is missing: " + name
            );
        }

        return value.trim();
    }
}
