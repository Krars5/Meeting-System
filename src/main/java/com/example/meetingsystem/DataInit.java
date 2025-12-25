package com.example.meetingsystem;

import com.example.meetingsystem.model.User;
import com.example.meetingsystem.repo.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Component
public class DataInit {
    @Bean
    public CommandLineRunner init(UserRepository userRepo) {
        return args -> {
            if (userRepo.count() == 0) {
                User admin = new User(); admin.setUsername("admin"); admin.setPassword("123456"); admin.setRole("ADMIN");
                userRepo.save(admin);

                User user = new User(); user.setUsername("zhangsan"); user.setPassword("123456"); user.setRole("USER");
                userRepo.save(user);
            }
        };
    }
}