package com.br.casa.config;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.br.casa.authentication.models.Role;
import com.br.casa.models.User;
import com.br.casa.repository.RoleRepository;
import com.br.casa.repository.UserRepository;

@Configuration
public class DataInitializer {

	private static final String ADMIN_LOGIN = "admin";
	private static final String ADMIN_PASSWORD = "admin@123";

	@Bean
	CommandLineRunner initializeSeedData(RoleRepository roleRepository, UserRepository userRepository,
			PasswordEncoder passwordEncoder) {
		return args -> {
			Role adminRole = roleRepository.findByDescription("ROLE_ADMIN");
			if (adminRole == null) {
				adminRole = new Role();
				adminRole.setDescription("Default administrator role");
				adminRole.setAuthority("ROLE_ADMIN");
				adminRole = roleRepository.save(adminRole);
			}

			Optional<User> adminUserOptional = userRepository.findByLogin(ADMIN_LOGIN);
			User adminUser;
			if (adminUserOptional.isEmpty()) {
				adminUser = new User();
				adminUser.setName("Administrator");
				adminUser.setLogin(ADMIN_LOGIN);
				adminUser.setEmail("admin@casa.local");
				adminUser.getRoles().add(adminRole);
				adminUser.setPasswordLastChanged(LocalDateTime.now());
				adminUser.setForcePasswordChange(false);
				adminUser.setActive(true);
				adminUser.setRegistrationCompleted(true);
			} else {
				adminUser = adminUserOptional.get();
			}

			adminUser.setPassword(passwordEncoder.encode(ADMIN_PASSWORD));
			userRepository.save(adminUser);
		};
	}
}
