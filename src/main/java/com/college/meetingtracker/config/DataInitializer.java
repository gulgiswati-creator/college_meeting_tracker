
package com.college.meetingtracker.config;

import com.college.meetingtracker.model.User;
import com.college.meetingtracker.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedUsers(
            UserRepository users,
            PasswordEncoder encoder) {

        return args -> {
            create(users, encoder, "System Admin",
                    "admin@college.com", "Admin@123",
                    "ADMIN", "Administration");

            create(users, encoder, "Principal",
                    "principal@college.com", "Principal@123",
                    "PRINCIPAL", "Administration");

            create(users, encoder, "Head of Department",
                    "hod@college.com", "Hod@123",
                    "HOD", "Computer Science");

            create(users, encoder, "Faculty Member",
                    "faculty@college.com", "Faculty@123",
                    "FACULTY", "Computer Science");

            create(users, encoder, "Security Officer",
                    "security@college.com", "Security@123",
                    "SECURITY", "Administration");
        };
    }

    private void create(
            UserRepository repo,
            PasswordEncoder encoder,
            String name,
            String email,
            String rawPassword,
            String role,
            String department) {

        if (repo.findByEmail(email).isEmpty()) {
            repo.save(new User(
                    name,
                    email,
                    encoder.encode(rawPassword),
                    role,
                    department));
        }
    }
}
