package com.medhir.rest.initializer;

import com.medhir.rest.model.Role;
import com.medhir.rest.model.UserAccount;
import com.medhir.rest.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;

@Component
public class SuperAdminInitializer implements CommandLineRunner {

    private final UserAccountRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    // Use constructor injection for dependencies
    public SuperAdminInitializer(UserAccountRepository userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        String superAdminEmail = "superadmin@gmail.com";
        String plainPassword = "medhir@123";  // set simple password here

        if (userRepo.findByEmail(superAdminEmail).isEmpty()) {
            UserAccount superAdmin = UserAccount.builder()
                    .email(superAdminEmail)
                    // Encode the password just before saving
                    .password(passwordEncoder.encode(plainPassword))
                    .roles(Collections.singleton(Role.SUPERADMIN))
                    .build();

            userRepo.save(superAdmin);
            System.out.println("Superadmin user with encoded password created.");
       }
    }
}